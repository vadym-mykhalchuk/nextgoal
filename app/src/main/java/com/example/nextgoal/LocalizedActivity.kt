package com.nextgoal.app

import android.os.Bundle
import androidx.appcompat.app.AppCompatActivity

import com.nextgoal.app.tracking.UserActivityTracker
import android.view.ViewGroup

open class LocalizedActivity : AppCompatActivity() {

    private var bannerAdController: BannerAdController? = null

    override fun onCreate(savedInstanceState: Bundle?) {
        LanguageManager.applySavedLocale(this)
        super.onCreate(savedInstanceState)
    }

    protected fun setupBannerAds(container: ViewGroup?) {
        if (container == null) {
            bannerAdController?.onDestroy()
            bannerAdController = null
            return
        }

        bannerAdController?.onDestroy()
        bannerAdController = BannerAdController(this, container)
        bannerAdController?.refresh()
    }

    override fun onResume() {
        super.onResume()
        UserActivityTracker.recordAppVisit(this)
        DailyContributionReminderNotifier.updateReminderNotification(this)
        bannerAdController?.refresh()
        bannerAdController?.onResume()
    }

    override fun onPause() {
        bannerAdController?.onPause()
        super.onPause()
    }

    override fun onDestroy() {
        bannerAdController?.onDestroy()
        bannerAdController = null
        super.onDestroy()
    }
}
