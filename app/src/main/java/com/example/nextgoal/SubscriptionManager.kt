package com.nextgoal.app

import android.app.Activity
import android.content.Context
import com.android.billingclient.api.AcknowledgePurchaseParams
import com.android.billingclient.api.BillingClient
import com.android.billingclient.api.BillingClientStateListener
import com.android.billingclient.api.BillingFlowParams
import com.android.billingclient.api.BillingResult
import com.android.billingclient.api.ProductDetails
import com.android.billingclient.api.Purchase
import com.android.billingclient.api.PurchasesUpdatedListener
import com.android.billingclient.api.QueryProductDetailsParams
import com.android.billingclient.api.QueryPurchasesParams
import com.android.billingclient.api.PendingPurchasesParams
import java.util.concurrent.CopyOnWriteArraySet

object SubscriptionManager : PurchasesUpdatedListener {

    sealed interface PurchaseResult {
        data object Success : PurchaseResult
        data object Cancelled : PurchaseResult
        data object Pending : PurchaseResult
        data class Failed(val message: String) : PurchaseResult
    }

    private enum class EntitlementState {
        ACTIVE,
        PENDING,
        NONE
    }

    private const val PREFS_NAME = "subscription_prefs"
    private const val KEY_AD_FREE = "is_ad_free"

    @Volatile
    private var billingClient: BillingClient? = null

    @Volatile
    private var productDetails: ProductDetails? = null

    @Volatile
    private var appContext: Context? = null

    private var pendingPurchaseCallback: ((PurchaseResult) -> Unit)? = null
    private val adFreeListeners = CopyOnWriteArraySet<(Boolean) -> Unit>()

    fun initialize(context: Context) {
        val applicationContext = context.applicationContext
        appContext = applicationContext
        withConnectedClient(
            context = applicationContext,
            onReady = { client ->
                queryProductDetails(client, null)
                refreshPurchasesInternal(client, null)
            },
            onError = { /* Keep cached state. */ }
        )
    }

    fun isAdFree(context: Context): Boolean {
        return context.getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE)
            .getBoolean(KEY_AD_FREE, false)
    }

    fun addListener(listener: (Boolean) -> Unit) {
        adFreeListeners.add(listener)
    }

    fun removeListener(listener: (Boolean) -> Unit) {
        adFreeListeners.remove(listener)
    }

    fun launchSubscriptionPurchase(
        activity: Activity,
        callback: (PurchaseResult) -> Unit
    ) {
        pendingPurchaseCallback = callback
        initialize(activity.applicationContext)
        withConnectedClient(
            context = activity.applicationContext,
            onReady = { client ->
                val cachedDetails = productDetails
                if (cachedDetails != null) {
                    launchBillingFlow(activity, client, cachedDetails)
                    return@withConnectedClient
                }

                queryProductDetails(client) { details ->
                    if (details == null) {
                        resolvePendingCallback(
                            PurchaseResult.Failed(
                                activity.getString(R.string.subscription_purchase_unavailable)
                            )
                        )
                        return@queryProductDetails
                    }
                    launchBillingFlow(activity, client, details)
                }
            },
            onError = { billingResult ->
                val message = billingResult.debugMessage
                    .takeIf { it.isNotBlank() }
                    ?: activity.getString(R.string.subscription_purchase_unavailable)
                resolvePendingCallback(PurchaseResult.Failed(message))
            }
        )
    }

    fun restorePurchases(context: Context, callback: (Boolean) -> Unit) {
        initialize(context.applicationContext)
        withConnectedClient(
            context = context.applicationContext,
            onReady = { client -> refreshPurchasesInternal(client, callback) },
            onError = { callback(isAdFree(context)) }
        )
    }

    fun refreshPurchases(context: Context, callback: ((Boolean) -> Unit)? = null) {
        initialize(context.applicationContext)
        withConnectedClient(
            context = context.applicationContext,
            onReady = { client -> refreshPurchasesInternal(client, callback) },
            onError = { callback?.invoke(isAdFree(context)) }
        )
    }

    override fun onPurchasesUpdated(
        billingResult: BillingResult,
        purchases: MutableList<Purchase>?
    ) {
        when (billingResult.responseCode) {
            BillingClient.BillingResponseCode.OK -> {
                val purchaseList = purchases.orEmpty()
                val entitlementState = handlePurchasesInternal(purchaseList)
                when (entitlementState) {
                    EntitlementState.ACTIVE -> resolvePendingCallback(PurchaseResult.Success)
                    EntitlementState.PENDING -> resolvePendingCallback(PurchaseResult.Pending)
                    EntitlementState.NONE -> resolvePendingCallback(
                        PurchaseResult.Failed("No matching subscription purchase found.")
                    )
                }
            }

            BillingClient.BillingResponseCode.USER_CANCELED -> {
                resolvePendingCallback(PurchaseResult.Cancelled)
            }

            BillingClient.BillingResponseCode.ITEM_ALREADY_OWNED -> {
                val context = appContext
                if (context != null) {
                    refreshPurchases(context) { isAdFree ->
                        if (isAdFree) {
                            resolvePendingCallback(PurchaseResult.Success)
                        } else {
                            resolvePendingCallback(
                                PurchaseResult.Failed(
                                    context.getString(R.string.subscription_purchase_unavailable)
                                )
                            )
                        }
                    }
                } else {
                    resolvePendingCallback(PurchaseResult.Failed(billingResult.debugMessage))
                }
            }

            else -> {
                val message = billingResult.debugMessage
                    .takeIf { it.isNotBlank() }
                    ?: "Billing flow failed with code ${billingResult.responseCode}."
                resolvePendingCallback(PurchaseResult.Failed(message))
            }
        }
    }

    private fun launchBillingFlow(
        activity: Activity,
        client: BillingClient,
        details: ProductDetails
    ) {
        val offerToken = details.subscriptionOfferDetails
            ?.firstOrNull()
            ?.offerToken

        if (offerToken.isNullOrBlank()) {
            resolvePendingCallback(
                PurchaseResult.Failed(activity.getString(R.string.subscription_purchase_unavailable))
            )
            return
        }

        val productDetailsParams = BillingFlowParams.ProductDetailsParams.newBuilder()
            .setProductDetails(details)
            .setOfferToken(offerToken)
            .build()

        val flowParams = BillingFlowParams.newBuilder()
            .setProductDetailsParamsList(listOf(productDetailsParams))
            .build()

        val launchResult = client.launchBillingFlow(activity, flowParams)
        if (launchResult.responseCode != BillingClient.BillingResponseCode.OK) {
            val message = launchResult.debugMessage
                .takeIf { it.isNotBlank() }
                ?: activity.getString(R.string.subscription_purchase_unavailable)
            resolvePendingCallback(PurchaseResult.Failed(message))
        }
    }

    private fun refreshPurchasesInternal(
        client: BillingClient,
        callback: ((Boolean) -> Unit)?
    ) {
        val params = QueryPurchasesParams.newBuilder()
            .setProductType(BillingClient.ProductType.SUBS)
            .build()

        client.queryPurchasesAsync(params) { billingResult, purchases ->
            if (billingResult.responseCode != BillingClient.BillingResponseCode.OK) {
                val context = appContext
                callback?.invoke(context?.let(::isAdFree) ?: false)
                return@queryPurchasesAsync
            }

            val entitlement = handlePurchasesInternal(purchases)
            callback?.invoke(entitlement == EntitlementState.ACTIVE)
        }
    }

    private fun queryProductDetails(
        client: BillingClient,
        callback: ((ProductDetails?) -> Unit)?
    ) {
        val context = appContext
        if (context == null) {
            callback?.invoke(null)
            return
        }

        val productId = context.getString(R.string.billing_no_ads_product_id)
        val product = QueryProductDetailsParams.Product.newBuilder()
            .setProductId(productId)
            .setProductType(BillingClient.ProductType.SUBS)
            .build()

        val params = QueryProductDetailsParams.newBuilder()
            .setProductList(listOf(product))
            .build()

        client.queryProductDetailsAsync(params) { billingResult, detailsList ->
            if (billingResult.responseCode != BillingClient.BillingResponseCode.OK) {
                callback?.invoke(null)
                return@queryProductDetailsAsync
            }

            productDetails = detailsList.firstOrNull()
            callback?.invoke(productDetails)
        }
    }

    private fun handlePurchasesInternal(purchases: List<Purchase>): EntitlementState {
        val context = appContext ?: return EntitlementState.NONE
        val productId = context.getString(R.string.billing_no_ads_product_id)
        val matchingPurchases = purchases.filter { purchase ->
            purchase.products.contains(productId)
        }

        val hasActive = matchingPurchases.any { it.purchaseState == Purchase.PurchaseState.PURCHASED }
        val hasPending = matchingPurchases.any { it.purchaseState == Purchase.PurchaseState.PENDING }

        matchingPurchases
            .filter { purchase ->
                purchase.purchaseState == Purchase.PurchaseState.PURCHASED &&
                    !purchase.isAcknowledged
            }
            .forEach { purchase ->
                val acknowledgeParams = AcknowledgePurchaseParams.newBuilder()
                    .setPurchaseToken(purchase.purchaseToken)
                    .build()
                val client = billingClient ?: return@forEach
                client.acknowledgePurchase(acknowledgeParams) { /* no-op */ }
            }

        updateAdFreeState(context, hasActive)
        return when {
            hasActive -> EntitlementState.ACTIVE
            hasPending -> EntitlementState.PENDING
            else -> EntitlementState.NONE
        }
    }

    private fun updateAdFreeState(context: Context, enabled: Boolean) {
        val preferences = context.getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE)
        val current = preferences.getBoolean(KEY_AD_FREE, false)
        if (current == enabled) return

        preferences.edit()
            .putBoolean(KEY_AD_FREE, enabled)
            .apply()

        adFreeListeners.forEach { listener -> listener(enabled) }
    }

    private fun resolvePendingCallback(result: PurchaseResult) {
        pendingPurchaseCallback?.invoke(result)
        pendingPurchaseCallback = null
    }

    private fun withConnectedClient(
        context: Context,
        onReady: (BillingClient) -> Unit,
        onError: (BillingResult) -> Unit
    ) {
        val client = getOrCreateClient(context)
        if (client.isReady) {
            onReady(client)
            return
        }

        client.startConnection(object : BillingClientStateListener {
            override fun onBillingSetupFinished(billingResult: BillingResult) {
                if (billingResult.responseCode == BillingClient.BillingResponseCode.OK) {
                    onReady(client)
                } else {
                    onError(billingResult)
                }
            }

            override fun onBillingServiceDisconnected() {
                // Reconnection will happen on the next explicit call.
            }
        })
    }

    private fun getOrCreateClient(context: Context): BillingClient {
        val existing = billingClient
        if (existing != null) return existing

        val created = BillingClient.newBuilder(context.applicationContext)
            .enablePendingPurchases(
                PendingPurchasesParams.newBuilder()
                    .enableOneTimeProducts()
                    .build()
            )
            .setListener(this)
            .build()
        billingClient = created
        return created
    }
}
