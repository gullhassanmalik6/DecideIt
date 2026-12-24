// AGP 9.0 through 9.5 defaults to Kotlin 2.2.10. Declaring the Kotlin Gradle plugin
// here selects 2.3.21 without applying org.jetbrains.kotlin.android, which conflicts
// with AGP's built-in Kotlin.
buildscript {
    dependencies {
        classpath(libs.kotlin.gradlePlugin)
    }
}

plugins {
    alias(libs.plugins.android.application) apply false
    alias(libs.plugins.hilt) apply false
    alias(libs.plugins.ksp) apply false
}
