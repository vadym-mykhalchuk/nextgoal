package com.nextgoal.app

import android.content.ActivityNotFoundException
import android.content.Intent
import android.net.Uri
import android.os.Bundle
import android.view.View
import android.widget.Toast
import com.nextgoal.app.databinding.ActivitySubscriptionBinding

class SubscriptionActivity : LocalizedActivity() {

    private lateinit var binding: ActivitySubscriptionBinding

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        binding = ActivitySubscriptionBinding.inflate(layoutInflater)
        setContentView(binding.root)

        SubscriptionManager.initialize(applicationContext)
        bindActions()
    }

    override fun onResume() {
        super.onResume()
        updateUiState()
        SubscriptionManager.refreshPurchases(this) {
            runOnUiThread { updateUiState() }
        }
    }

    private fun bindActions() {
        binding.closeButton.setOnClickListener { finish() }
        binding.restoreButton.setOnClickListener { restorePurchases() }
        binding.manageButton.setOnClickListener { openSubscriptionCenter() }
    }

    private fun updateUiState() {
        val adFreeEnabled = SubscriptionManager.isAdFree(this)
        binding.subscriptionStatus.text = if (adFreeEnabled) {
            getString(R.string.subscription_status_active)
        } else {
            getString(R.string.subscription_status_inactive)
        }

        binding.subscribeButton.text = if (adFreeEnabled) {
            getString(R.string.subscription_manage_button)
        } else {
            getString(R.string.subscription_subscribe_button)
        }

        binding.subscribeButton.setOnClickListener {
            if (SubscriptionManager.isAdFree(this)) {
                openSubscriptionCenter()
            } else {
                startPurchase()
            }
        }
    }

    private fun startPurchase() {
        setLoading(true)
        SubscriptionManager.launchSubscriptionPurchase(this) { result ->
            runOnUiThread {
                setLoading(false)
                when (result) {
                    SubscriptionManager.PurchaseResult.Success -> {
                        showToast(R.string.subscription_purchase_success)
                    }

                    SubscriptionManager.PurchaseResult.Cancelled -> {
                        showToast(R.string.subscription_purchase_cancelled)
                    }

                    SubscriptionManager.PurchaseResult.Pending -> {
                        showToast(R.string.subscription_purchase_pending)
                    }

                    is SubscriptionManager.PurchaseResult.Failed -> {
                        Toast.makeText(
                            this,
                            result.message,
                            Toast.LENGTH_LONG
                        ).show()
                    }
                }
                updateUiState()
            }
        }
    }

    private fun restorePurchases() {
        setLoading(true)
        SubscriptionManager.restorePurchases(this) { adFreeEnabled ->
            runOnUiThread {
                setLoading(false)
                if (adFreeEnabled) {
                    showToast(R.string.subscription_restore_success)
                } else {
                    showToast(R.string.subscription_restore_not_found)
                }
                updateUiState()
            }
        }
    }

    private fun openSubscriptionCenter() {
        val productId = getString(R.string.billing_no_ads_product_id)
        val uri = Uri.parse(
            "https://play.google.com/store/account/subscriptions?sku=$productId&package=$packageName"
        )
        val intent = Intent(Intent.ACTION_VIEW, uri)
        runCatching { startActivity(intent) }
            .onFailure {
                if (it is ActivityNotFoundException) {
                    showToast(R.string.subscription_purchase_unavailable)
                }
            }
    }

    private fun setLoading(isLoading: Boolean) {
        binding.subscriptionProgress.visibility = if (isLoading) View.VISIBLE else View.GONE
        binding.subscribeButton.isEnabled = !isLoading
        binding.restoreButton.isEnabled = !isLoading
        binding.manageButton.isEnabled = !isLoading
    }

    private fun showToast(messageRes: Int) {
        Toast.makeText(this, messageRes, Toast.LENGTH_SHORT).show()
    }
}
