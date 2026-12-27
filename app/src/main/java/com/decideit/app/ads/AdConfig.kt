package com.decideit.app.ads

/**
 * Central place for AdMob ad unit ids.
 *
 * These are Google's official TEST ad units — they always serve test ads and
 * are safe for development and store-review builds.
 *
 * TODO before release: replace with the real ad unit ids from the AdMob
 * account (app open + banner), and replace the APPLICATION_ID meta-data in
 * AndroidManifest.xml with the real AdMob app id.
 */
object AdConfig {
    // Test App Open ad unit.
    const val APP_OPEN_AD_UNIT_ID = "ca-app-pub-3940256099942544/9257395921"

    // Test Banner ad unit.
    const val BANNER_AD_UNIT_ID = "ca-app-pub-3940256099942544/6300978111"
}
