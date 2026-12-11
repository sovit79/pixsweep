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
import com.google.android.gms.ads.rewarded.RewardItem
import com.google.android.gms.ads.rewarded.RewardedAd
import com.google.android.gms.ads.rewarded.RewardedAdLoadCallback
import com.sovit.pixsweep.BuildConfig

/**
 * Ad surface owner: interstitial (session end), rewarded (quota top-up),
 * banner (dashboard/trash — hosted by AdBanner composable).
 * Google's official test unit IDs until real ones are created in AdMob.
 */
class AdsManager private constructor(context: Context) {

    private var interstitial: InterstitialAd? = null
    private var rewarded: RewardedAd? = null
    private var initializing = false

    init {
        initializing = true
        MobileAds.initialize(context) {
            initializing = false
            loadInterstitial(context)
            loadRewarded(context)
        }
    }

    fun loadInterstitial(context: Context) {
        InterstitialAd.load(
            context, BuildConfig.ADMOB_INTERSTITIAL, AdRequest.Builder().build(),
            object : InterstitialAdLoadCallback() {
                override fun onAdLoaded(ad: InterstitialAd) { interstitial = ad }
                override fun onAdFailedToLoad(error: LoadAdError) { interstitial = null }
            }
        )
    }

    fun loadRewarded(context: Context) {
        RewardedAd.load(
            context, BuildConfig.ADMOB_REWARDED, AdRequest.Builder().build(),
            object : RewardedAdLoadCallback() {
                override fun onAdLoaded(ad: RewardedAd) { rewarded = ad }
                override fun onAdFailedToLoad(error: LoadAdError) { rewarded = null }
            }
        )
    }

    fun isRewardedReady(): Boolean = rewarded != null

    /** onReward fires only when the user actually earns the reward. */
    fun showRewarded(activity: Activity?, onReward: () -> Unit, onDismissed: () -> Unit) {
        if (activity == null) { onDismissed(); return }
        val ad = rewarded ?: run {
            loadRewarded(activity)
            onDismissed()
            return
        }
        ad.fullScreenContentCallback = object : FullScreenContentCallback() {
            override fun onAdDismissedFullScreenContent() {
                rewarded = null
                loadRewarded(activity)
                onDismissed()
            }

            override fun onAdFailedToShowFullScreenContent(e: AdError) {
                rewarded = null
                onDismissed()
            }
        }
        ad.show(activity) { _: RewardItem -> onReward() }
    }

    fun showInterstitial(activity: Activity?) {
        val ad = interstitial ?: if (!initializing) {
            activity?.let { loadInterstitial(it) }
            return
        } else return
        activity ?: return
        ad.fullScreenContentCallback = object : FullScreenContentCallback() {
            override fun onAdDismissedFullScreenContent() {
                interstitial = null
                loadInterstitial(activity)
            }

            override fun onAdFailedToShowFullScreenContent(e: AdError) {
                interstitial = null
            }
        }
        ad.show(activity)
    }

    fun bannerUnitId(): String = BuildConfig.ADMOB_BANNER

    companion object {
        @Volatile private var instance: AdsManager? = null

        fun get(context: Context): AdsManager =
            instance ?: synchronized(this) {
                instance ?: AdsManager(context.applicationContext).also { instance = it }
            }
    }
}
