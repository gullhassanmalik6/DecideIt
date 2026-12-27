package com.decideit.app

import android.app.Application
import com.decideit.app.ads.AppOpenAdManager
import com.decideit.app.core.ui.GameFx
import dagger.hilt.android.HiltAndroidApp

@HiltAndroidApp
class DecideItApplication : Application() {
    val openAds by lazy { AppOpenAdManager(this) }

    override fun onCreate() {
        super.onCreate()
        GameFx.init(this)
    }
}
