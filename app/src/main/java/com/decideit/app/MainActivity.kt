package com.decideit.app

import android.os.Bundle
import android.os.SystemClock
import android.view.MotionEvent
import androidx.activity.enableEdgeToEdge
import androidx.appcompat.app.AppCompatActivity
import androidx.core.splashscreen.SplashScreen.Companion.installSplashScreen
import androidx.core.view.ViewCompat
import androidx.core.view.WindowInsetsCompat
import androidx.core.view.isVisible
import androidx.lifecycle.lifecycleScope
import androidx.navigation.NavOptions
import androidx.navigation.fragment.NavHostFragment
import com.decideit.app.core.ui.GameFx
import com.decideit.app.databinding.ActivityMainBinding
import com.decideit.app.domain.repository.PreferencesRepository
import dagger.hilt.android.AndroidEntryPoint
import javax.inject.Inject
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.launch

@AndroidEntryPoint
class MainActivity : AppCompatActivity() {
    @Inject lateinit var preferencesRepository: PreferencesRepository
    private var bannerRequested = false

    override fun onCreate(savedInstanceState: Bundle?) {
        val splashScreen = installSplashScreen()
        val splashStart = SystemClock.uptimeMillis()
        splashScreen.setKeepOnScreenCondition {
            SystemClock.uptimeMillis() - splashStart < 900
        }
        super.onCreate(savedInstanceState)
        enableEdgeToEdge()
        val binding = ActivityMainBinding.inflate(layoutInflater)
        setContentView(binding.root)
        ViewCompat.setOnApplyWindowInsetsListener(binding.root) { view, insets ->
            val bars = insets.getInsets(WindowInsetsCompat.Type.systemBars() or WindowInsetsCompat.Type.ime())
            view.setPadding(bars.left, bars.top, bars.right, bars.bottom)
            WindowInsetsCompat.CONSUMED
        }
        // Ads: in the EEA/UK, Google requires user consent (UMP) before ads
        // can be requested. Gather consent first, then load the banner.
        binding.bannerAd.adListener = object : com.google.android.gms.ads.AdListener() {
            override fun onAdLoaded() {
                binding.bannerAd.isVisible = true
            }
        }
        val consentInformation = com.google.android.ump.UserMessagingPlatform.getConsentInformation(this)
        fun loadBannerIfAllowed() {
            if (consentInformation.canRequestAds() && !bannerRequested) {
                bannerRequested = true
                com.google.android.gms.ads.MobileAds.initialize(this) {}
                binding.bannerAd.loadAd(com.google.android.gms.ads.AdRequest.Builder().build())
            }
        }
        val consentParams = com.google.android.ump.ConsentRequestParameters.Builder().build()
        consentInformation.requestConsentInfoUpdate(
            this,
            consentParams,
            {
                com.google.android.ump.UserMessagingPlatform.loadAndShowConsentFormIfRequired(this) {
                    loadBannerIfAllowed()
                }
            },
            { loadBannerIfAllowed() },
        )
        loadBannerIfAllowed()
        val navHost = supportFragmentManager.findFragmentById(R.id.nav_host_fragment) as NavHostFragment
        val navController = navHost.navController
        val topLevel = setOf(
            R.id.homeFragment,
            R.id.savedFragment,
            R.id.toolsFragment,
            R.id.historyFragment,
        )
        binding.bottomNav.setOnItemSelectedListener { item ->
            if (navController.currentDestination?.id != item.itemId) {
                navController.navigate(
                    item.itemId,
                    null,
                    NavOptions.Builder()
                        .setLaunchSingleTop(true)
                        .setRestoreState(true)
                        .setPopUpTo(R.id.homeFragment, inclusive = false, saveState = true)
                        .build(),
                )
            }
            true
        }
        navController.addOnDestinationChangedListener { _, destination, _ ->
            binding.bottomNav.isVisible = destination.id in topLevel
            if (destination.id in topLevel) {
                binding.bottomNav.menu.findItem(destination.id)?.isChecked = true
            }
        }
        lifecycleScope.launch {
            preferencesRepository.preferences.collect { prefs ->
                GameFx.soundEnabled = prefs.soundEnabled
            }
        }
        if (savedInstanceState == null) {
            lifecycleScope.launch {
                val complete = preferencesRepository.preferences.first().onboardingComplete
                if (!complete) {
                    navController.navigate(R.id.onboardingFragment)
                }
            }
        }
    }

    override fun dispatchTouchEvent(ev: MotionEvent): Boolean {
        if (ev.actionMasked == MotionEvent.ACTION_DOWN) {
            GameFx.drop()
        }
        return super.dispatchTouchEvent(ev)
    }
}
