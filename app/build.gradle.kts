import com.google.gms.googleservices.GoogleServicesPlugin.MissingGoogleServicesStrategy

plugins {
  alias(libs.plugins.android.application)
  alias(libs.plugins.kotlin.compose)
  alias(libs.plugins.kotlin.serialization)
  alias(libs.plugins.google.devtools.ksp)
  alias(libs.plugins.google.services)
}

android {
  namespace = "com.example"
  compileSdk { version = release(36) { minorApiLevel = 1 } }

  flavorDimensions += "distribution"

  productFlavors {
    create("github") {
      dimension = "distribution"
      buildConfigField("Boolean", "ENABLE_GITHUB_UPDATER", "true")
    }
    create("play") {
      dimension = "distribution"
      applicationId = "com.davooplayer.app"
      buildConfigField("Boolean", "ENABLE_GITHUB_UPDATER", "false")
    }
  }

  defaultConfig {
    applicationId = "com.aistudio.sonoramusic.vfkcrq"
    minSdk = 24
    targetSdk = 36
    versionCode = 20
    versionName = "2.3.1"

    testInstrumentationRunner = "androidx.test.runner.AndroidJUnitRunner"
  }

  // Do not remove or modify these signingConfigs. They are necessary for building, installing,
  // and updating Android apps in AI Studio.
  signingConfigs {
    create("release") {
      val releaseKeystore = file("release.jks")
      if (releaseKeystore.exists()) {
        storeFile = releaseKeystore
        storePassword = System.getenv("KEYSTORE_PASSWORD")
        keyAlias = System.getenv("KEY_ALIAS")
        keyPassword = System.getenv("KEY_PASSWORD")
      } else {
        val keystorePath = System.getenv("KEYSTORE_PATH
