package com.nextgoal.app

import android.content.Context
import com.google.android.gms.ads.MobileAds

object AdsManager {

    @Volatile
    private var initialized = false

    fun initialize(context: Context) {
        if (initialized) return
        MobileAds.initialize(context.applicationContext)
        initialized = true
    }
}
