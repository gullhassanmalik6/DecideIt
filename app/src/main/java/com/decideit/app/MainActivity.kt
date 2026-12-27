package com.decideit.app

import android.os.Bundle
import com.decideit.app.core.ui.toNightMode
import com.google.android.gms.ads.AdView
import com.google.android.gms.ads.AdSize
import com.google.android.gms.ads.AdRequest
import com.google.android.gms.ads.AdListener
import com.google.android.gms.ads.MobileAds
import com.google.android.ump.UserMessagingPlatform
import com.google.android.ump.ConsentRequestParameters
import com.google.android.ump.ConsentInformation
import com.decideit.app.ads.AdConfig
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
    private lateinit var binding: ActivityMainBinding
    private val openAds get() = (application as DecideItApplication).openAds
    private val consent by lazy { UserMessagingPlatform.getConsentInformation(this) }
    val privacyRequired = kotlinx.coroutines.flow.MutableStateFlow(false)
    private var banner: AdView? = null
    private var consentStarted = false
    private var allowed = false
    private var eligible = false
    private var prefsReady = false

    override fun onCreate(savedInstanceState: Bundle?) {
        val splashScreen = installSplashScreen()
        splashScreen.setKeepOnScreenCondition { !prefsReady }
        super.onCreate(savedInstanceState)
        enableEdgeToEdge()
        binding = ActivityMainBinding.inflate(layoutInflater)
        setContentView(binding.root)
        ViewCompat.setOnApplyWindowInsetsListener(binding.root) { view, insets ->
            val bars = insets.getInsets(WindowInsetsCompat.Type.systemBars() or WindowInsetsCompat.Type.ime())
            view.setPadding(bars.left, bars.top, bars.right, bars.bottom)
            WindowInsetsCompat.CONSUMED
        }
        openAds.setAllowed(false)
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
            eligible = destination.id in topLevel
            updateAds()
            if (destination.id in topLevel) {
                binding.bottomNav.menu.findItem(destination.id)?.isChecked = true
            }
        }
        lifecycleScope.launch {
            preferencesRepository.preferences.collect { prefs ->
                GameFx.soundEnabled = prefs.soundEnabled
                GameFx.reduceMotion = prefs.reduceMotion
                if (!prefsReady) {
                    prefsReady = true
                    androidx.appcompat.app.AppCompatDelegate.setDefaultNightMode(prefs.themeMode.toNightMode())
                    if (!prefs.onboardingComplete && navController.currentDestination?.id == R.id.homeFragment) {
                        navController.navigate(R.id.onboardingFragment)
                    }
                }
                if (prefs.onboardingComplete && !consentStarted) {
                    consentStarted = true
                    consent.requestConsentInfoUpdate(this@MainActivity, ConsentRequestParameters.Builder().build(), {
                        if (!isDestroyed && !isFinishing) {
                            UserMessagingPlatform.loadAndShowConsentFormIfRequired(this@MainActivity) { applyConsent() }
                        }
                    }, { applyConsent() })
                }
            }
        }
    }

    private fun applyConsent() {
        if (isDestroyed || isFinishing) return
        privacyRequired.value = consent.privacyOptionsRequirementStatus ==
            ConsentInformation.PrivacyOptionsRequirementStatus.REQUIRED
        allowed = consent.canRequestAds()
        if (allowed) MobileAds.initialize(applicationContext) {}
        updateAds()
    }

    fun showPrivacyChoices() {
        allowed = false
        updateAds()
        UserMessagingPlatform.showPrivacyOptionsForm(this) { error ->
            if (error != null && !isDestroyed) {
                android.widget.Toast.makeText(this, R.string.privacy_error, android.widget.Toast.LENGTH_LONG).show()
            }
            applyConsent()
        }
    }

    private fun updateAds() {
        val permitted = allowed && consent.canRequestAds()
        openAds.eligible = eligible && permitted
        openAds.setAllowed(permitted)
        if (!eligible || !permitted) {
            clearBanner()
            return
        }
        if (banner != null) return
        val ad = AdView(this)
        banner = ad
        ad.setAdSize(AdSize.BANNER)
        ad.adUnitId = AdConfig.BANNER_AD_UNIT_ID
        ad.adListener = object : AdListener() {
            override fun onAdLoaded() {
                if (banner === ad && eligible && allowed && consent.canRequestAds()) {
                    binding.bannerAd.isVisible = true
                }
            }
        }
        binding.bannerAd.addView(ad, android.widget.FrameLayout.LayoutParams(
            android.view.ViewGroup.LayoutParams.WRAP_CONTENT,
            android.view.ViewGroup.LayoutParams.WRAP_CONTENT, android.view.Gravity.CENTER
        ))
        ad.loadAd(AdRequest.Builder().build())
    }

    private fun clearBanner() {
        val old = banner
        banner = null
        binding.bannerAd.isVisible = false
        binding.bannerAd.removeAllViews()
        old?.destroy()
    }

    override fun onPause() {
        banner?.pause()
        super.onPause()
    }

    override fun onResume() {
        super.onResume()
        banner?.resume()
    }

    override fun onDestroy() {
        clearBanner()
        super.onDestroy()
    }
}
