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
 * Shows a Google AdMob App Open ad when the app starts and when the user
 * returns to the app.
 *
 * Behaviour notes:
 * - On a cold start the ad is loaded right away and shown as soon as it is
 *   ready, over the splash/loading experience; the user closes it and
 *   continues into the app.
 * - Returning to the app shows the ad again (standard app-open pattern).
 * - A loaded ad is kept for at most 4 hours, as recommended by Google.
 * - No ad is shown while another full-screen ad is already on screen.
 */
class AppOpenAdManager(private val application: Application) :
    Application.ActivityLifecycleCallbacks, DefaultLifecycleObserver {

    private var appOpenAd: AppOpenAd? = null
    private var loadTime: Long = 0
    private var isShowingAd = false
    private var currentActivity: Activity? = null
    private var showWhenLoaded = false

    init {
        application.registerActivityLifecycleCallbacks(this)
        ProcessLifecycleOwner.get().lifecycle.addObserver(this)
    }

    private fun loadAd(showOnLoad: Boolean = false) {
        if (showOnLoad) showWhenLoaded = true
        if (isAdAvailable()) {
            if (showWhenLoaded) {
                showWhenLoaded = false
                showAdIfAvailable()
            }
            return
        }
        AppOpenAd.load(
            application,
            AdConfig.APP_OPEN_AD_UNIT_ID,
            AdRequest.Builder().build(),
            object : AppOpenAd.AppOpenAdLoadCallback() {
                override fun onAdLoaded(ad: AppOpenAd) {
                    appOpenAd = ad
                    loadTime = Date().time
                    if (showWhenLoaded) {
                        showWhenLoaded = false
                        showAdIfAvailable()
                    }
                }

                override fun onAdFailedToLoad(error: LoadAdError) {
                    appOpenAd = null
                    showWhenLoaded = false
                }
            },
        )
    }

    private fun isAdAvailable(): Boolean =
        appOpenAd != null && Date().time - loadTime < MAX_AD_AGE_MS

    /** Called when the whole app moves to the foreground (start and returns). */
    override fun onStart(owner: LifecycleOwner) {
        // Cold start and every return: show the app open ad (loading it first
        // if needed, then showing it the moment it is ready).
        loadAd(showOnLoad = true)
    }

    private fun showAdIfAvailable() {
        val activity = currentActivity ?: return
        if (isShowingAd || !isAdAvailable()) return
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
