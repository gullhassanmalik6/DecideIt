package com.decideit.app.ads

import android.app.Activity
import android.app.Application
import android.os.Bundle
import androidx.lifecycle.DefaultLifecycleObserver
import androidx.lifecycle.LifecycleOwner
import androidx.lifecycle.ProcessLifecycleOwner
import com.google.android.gms.ads.AdError
import com.google.android.gms.ads.AdRequest
import com.google.android.gms.ads.FullScreenContentCallback
import com.google.android.gms.ads.LoadAdError
import com.google.android.gms.ads.appopen.AppOpenAd
import java.util.Date

/**
 * Shows a Google AdMob App Open ad when the app comes to the foreground.
 *
 * Behaviour notes:
 * - The very first cold start does not show an ad; the ad appears when the
 *   user returns to the app (the standard, policy-safe pattern).
 * - A loaded ad is kept for at most 4 hours, as recommended by Google.
 * - No ad is shown while another full-screen ad is already on screen.
 */
class AppOpenAdManager(private val application: Application) :
    Application.ActivityLifecycleCallbacks, DefaultLifecycleObserver {

    private var appOpenAd: AppOpenAd? = null
    private var loadTime: Long = 0
    private var isShowingAd = false
    private var currentActivity: Activity? = null
    var eligible = false
    private var allowed = false
    private var generation = 0
    private var loading = false
    private var backgroundedAt = 0L
    private var lastShown = 0L

    fun setAllowed(value: Boolean) {
        if (allowed == value) return
        allowed = value
        generation++
        loading = false
        appOpenAd = null
        if (allowed) loadAd()
    }

    private fun permitted() = allowed &&
        com.google.android.ump.UserMessagingPlatform.getConsentInformation(application).canRequestAds()

    init {
        application.registerActivityLifecycleCallbacks(this)
        ProcessLifecycleOwner.get().lifecycle.addObserver(this)
    }

    private fun loadAd() {
        if (!permitted() || loading || isAdAvailable()) return
        loading = true
        val request = generation
        AppOpenAd.load(
            application,
            AdConfig.APP_OPEN_AD_UNIT_ID,
            AdRequest.Builder().build(),
            object : AppOpenAd.AppOpenAdLoadCallback() {
                override fun onAdLoaded(ad: AppOpenAd) {
                    if (request != generation) return
                    loading = false
                    if (!permitted()) return
                    appOpenAd = ad
                    loadTime = Date().time
                }

                override fun onAdFailedToLoad(error: LoadAdError) {
                    if (request != generation) return
                    loading = false
                    appOpenAd = null
                }
            },
        )
    }

    private fun isAdAvailable(): Boolean =
        appOpenAd != null && Date().time - loadTime < MAX_AD_AGE_MS

    /** Called when the whole app moves to the foreground. */
    override fun onStop(owner: LifecycleOwner) {
        backgroundedAt = android.os.SystemClock.elapsedRealtime()
    }

    override fun onStart(owner: LifecycleOwner) {
        val now = android.os.SystemClock.elapsedRealtime()
        if (eligible && permitted() && backgroundedAt > 0L && now - backgroundedAt >= 120_000L &&
            (lastShown == 0L || now - lastShown >= 900_000L)
        ) showAdIfAvailable()
        backgroundedAt = 0L
        loadAd()
    }

    private fun showAdIfAvailable() {
        val activity = currentActivity ?: return
        if (activity !is com.decideit.app.MainActivity || activity.isFinishing || activity.isDestroyed ||
            !permitted() || isShowingAd || !isAdAvailable()
        ) return
        lastShown = android.os.SystemClock.elapsedRealtime()
        appOpenAd?.fullScreenContentCallback = object : FullScreenContentCallback() {
            override fun onAdDismissedFullScreenContent() {
                appOpenAd = null
                isShowingAd = false
                loadAd()
            }

            override fun onAdFailedToShowFullScreenContent(adError: AdError) {
                appOpenAd = null
                isShowingAd = false
                loadAd()
            }

            override fun onAdShowedFullScreenContent() {
                isShowingAd = true
            }
        }
        isShowingAd = true
        appOpenAd?.show(activity)
    }

    override fun onActivityCreated(activity: Activity, savedInstanceState: Bundle?) = Unit

    override fun onActivityStarted(activity: Activity) {
        currentActivity = activity
    }

    override fun onActivityResumed(activity: Activity) {
        currentActivity = activity
    }

    override fun onActivityPaused(activity: Activity) = Unit

    override fun onActivityStopped(activity: Activity) = Unit

    override fun onActivitySaveInstanceState(activity: Activity, outState: Bundle) = Unit

    override fun onActivityDestroyed(activity: Activity) {
        if (currentActivity === activity) currentActivity = null
    }

    private companion object {
        const val MAX_AD_AGE_MS = 4 * 60 * 60 * 1000L
    }
}
