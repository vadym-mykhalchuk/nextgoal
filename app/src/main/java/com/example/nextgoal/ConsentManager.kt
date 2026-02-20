package com.nextgoal.app

import android.app.Activity
import android.content.Context
import com.google.android.ump.ConsentInformation
import com.google.android.ump.ConsentRequestParameters
import com.google.android.ump.UserMessagingPlatform

object ConsentManager {

    @Volatile
    private var consentFlowCompleted = false

    fun requestConsentIfNeeded(activity: Activity, onCompleted: () -> Unit) {
        if (consentFlowCompleted) {
            onCompleted()
            return
        }

        val consentInformation = UserMessagingPlatform.getConsentInformation(activity)
        if (consentInformation.canRequestAds()) {
            consentFlowCompleted = true
            onCompleted()
            return
        }

        val requestParameters = ConsentRequestParameters.Builder().build()
        consentInformation.requestConsentInfoUpdate(
            activity,
            requestParameters,
            {
                UserMessagingPlatform.loadAndShowConsentFormIfRequired(activity) {
                    // Mark flow completed only when ads can actually be requested.
                    consentFlowCompleted = consentInformation.canRequestAds()
                    onCompleted()
                }
            },
            {
                onCompleted()
            }
        )
    }

    fun canRequestAds(context: Context): Boolean {
        val consentInformation: ConsentInformation = UserMessagingPlatform.getConsentInformation(context)
        return consentInformation.canRequestAds()
    }
}
