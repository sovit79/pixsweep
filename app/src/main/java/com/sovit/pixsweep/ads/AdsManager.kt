package com.sovit.pixsweep.ads

import android.app.Activity
import android.content.Context
import com.google.android.gms.ads.AdError
import com.google.android.gms.ads.AdRequest
import com.google.android.gms.ads.FullScreenContentCallback
import com.google.android.gms.ads.LoadAdError
import com.google.android.gms.ads.MobileAds
import com.google.android.gms.ads.interstitial.InterstitialAd
import com.google.android.gms.ads.interstitial.InterstitialAdLoadCallback
import com.sovit.pixsweep.BuildConfig

/**
 * Interstitial ads, shown after cleanup sessions for free users.
 * Uses Google's official test unit IDs until real AdMob units are created
 * (BuildConfig.ADMOB_INTERSTITIAL).
 */
class AdsManager private constructor(context: Context) {

    private var interstitial: InterstitialAd? = null
    private var initializing = false

    init {
        initializing = true
        MobileAds.initialize(context) { load(context) }
    }

    fun load(context: Context) {
        InterstitialAd.load(
            context, BuildConfig.ADMOB_INTERSTITIAL, AdRequest.Builder().build(),
            object : InterstitialAdLoadCallback() {
                override fun onAdLoaded(ad: InterstitialAd) { interstitial = ad }
                override fun onAdFailedToLoad(error: LoadAdError) { interstitial = null }
            }
        )
    }

    fun showInterstitial(activity: Activity?) {
        val ad = interstitial ?: if (!initializing) {
            activity?.let { load(it) }
            return
        } else return
        activity ?: return
        ad.fullScreenContentCallback = object : FullScreenContentCallback() {
            override fun onAdDismissedFullScreenContent() {
                interstitial = null
                load(activity)
            }

            override fun onAdFailedToShowFullScreenContent(e: AdError) {
                interstitial = null
            }
        }
        ad.show(activity)
    }

    companion object {
        @Volatile private var instance: AdsManager? = null

        fun get(context: Context): AdsManager =
            instance ?: synchronized(this) {
                instance ?: AdsManager(context.applicationContext).also { instance = it }
            }
    }
}
