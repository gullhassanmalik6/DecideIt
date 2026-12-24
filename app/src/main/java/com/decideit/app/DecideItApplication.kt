package com.decideit.app

import android.app.Application
import androidx.appcompat.app.AppCompatDelegate
import com.decideit.app.core.ui.GameFx
import com.decideit.app.core.ui.toNightMode
import com.decideit.app.domain.repository.PreferencesRepository
import com.decideit.app.ads.AppOpenAdManager
import com.google.android.gms.ads.MobileAds
import dagger.hilt.android.HiltAndroidApp
import javax.inject.Inject
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.runBlocking

@HiltAndroidApp
class DecideItApplication : Application() {
    @Inject lateinit var preferencesRepository: PreferencesRepository

    override fun onCreate() {
        super.onCreate()
        // Initialise the AdMob SDK on a background thread, then register the
        // app-open ad manager (banner ads are loaded by MainActivity).
        Thread {
            MobileAds.initialize(this) {}
        }.start()
        AppOpenAdManager(this)
        GameFx.init(this)
        // One short preferences read so the first frame uses the saved theme.
        val prefs = runBlocking { preferencesRepository.preferences.first() }
        GameFx.soundEnabled = prefs.soundEnabled
        AppCompatDelegate.setDefaultNightMode(prefs.themeMode.toNightMode())
    }
}
