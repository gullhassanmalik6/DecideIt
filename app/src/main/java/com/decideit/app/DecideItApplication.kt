package com.decideit.app

import android.app.Application
import com.decideit.app.ads.AppOpenAdManager
import dagger.hilt.android.HiltAndroidApp

@HiltAndroidApp
class DecideItApplication : Application() {
    val openAds by lazy { AppOpenAdManager(this) }
}
