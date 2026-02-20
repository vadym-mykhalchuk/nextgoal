package com.nextgoal.app

import android.app.Activity
import android.os.Build
import android.view.View
import android.view.ViewGroup
import com.google.android.gms.ads.AdListener
import com.google.android.gms.ads.AdRequest
import com.google.android.gms.ads.AdSize
import com.google.android.gms.ads.AdView
import com.google.android.gms.ads.LoadAdError

class BannerAdController(
    private val activity: Activity,
    private val container: ViewGroup
) {

    private var adView: AdView? = null

    fun refresh() {
        if (SubscriptionManager.isAdFree(activity)) {
            hideAndDestroy()
            return
        }

        AdsManager.initialize(activity.applicationContext)
        ConsentManager.requestConsentIfNeeded(activity) {
            if (isActivityUnavailable()) return@requestConsentIfNeeded
            if (!ConsentManager.canRequestAds(activity)) {
                hideAndDestroy()
                return@requestConsentIfNeeded
            }
            loadBannerIfNeeded()
        }
    }

    fun onResume() {
        adView?.resume()
    }

    fun onPause() {
        adView?.pause()
    }

    fun onDestroy() {
        hideAndDestroy()
    }

    private fun loadBannerIfNeeded() {
        if (adView != null) {
            container.visibility = View.VISIBLE
            return
        }

        val bannerId = activity.getString(R.string.admob_banner_ad_unit_id).trim()
        if (bannerId.isEmpty()) {
            hideAndDestroy()
            return
        }

        val view = AdView(activity).apply {
            adUnitId = bannerId
            setAdSize(AdSize.BANNER)
            adListener = object : AdListener() {
                override fun onAdLoaded() {
                    container.visibility = View.VISIBLE
                }

                override fun onAdFailedToLoad(loadAdError: LoadAdError) {
                    hideAndDestroy()
                }
            }
        }

        adView = view
        container.removeAllViews()
        container.addView(view)
        container.visibility = View.VISIBLE
        view.loadAd(AdRequest.Builder().build())
    }

    private fun hideAndDestroy() {
        adView?.destroy()
        adView = null
        container.removeAllViews()
        container.visibility = View.GONE
    }

    private fun isActivityUnavailable(): Boolean {
        return activity.isFinishing || (Build.VERSION.SDK_INT >= Build.VERSION_CODES.JELLY_BEAN_MR1 && activity.isDestroyed)
    }
}
