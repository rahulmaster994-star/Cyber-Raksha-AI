import java.util.Properties

plugins {
  alias(libs.plugins.android.application)
  alias(libs.plugins.compose.compiler)
  alias(libs.plugins.kotlin.serialization)
  alias(libs.plugins.ksp)
}

android {
  namespace = "com.cyberraksha.ai"
  compileSdk = 36

  val keystorePropsFile = sequenceOf(
    rootProject.file("../keystore.properties"),
    rootProject.file("keystore.properties")
  ).firstOrNull { it.exists() }
  val keystoreProps = Properties()
  if (keystorePropsFile != null) {
    keystorePropsFile.inputStream().use { keystoreProps.load(it) }
  }

  defaultConfig {
    applicationId = "com.cyberraksha.ai"
    minSdk = 26
    targetSdk = 36
    versionCode = 4
    versionName = "1.0.3"
    testInstrumentationRunner = "androidx.test.runner.AndroidJUnitRunner"
  }

  signingConfigs {
    if (keystorePropsFile != null) {
      create("release") {
        storeFile = file(keystoreProps.getProperty("storeFile") ?: error("Missing storeFile in keystore.properties"))
        storePassword = keystoreProps.getProperty("storePassword") ?: error("Missing storePassword in keystore.properties")
        keyAlias = keystoreProps.getProperty("keyAlias") ?: error("Missing keyAlias in keystore.properties")
        keyPassword = keystoreProps.getProperty("keyPassword") ?: error("Missing keyPassword in keystore.properties")
        enableV2Signing = true
        enableV3Signing = true
      }
    }
  }

  buildTypes {
    debug {
      isDebuggable = true
      buildConfigField("String", "BASE_URL", "\"https://cyberraksha-backend.onrender.com\"")
    }
    release {
      isMinifyEnabled = true
      isShrinkResources = true
      val releaseSigning = signingConfigs.findByName("release")
      if (releaseSigning != null) {
        signingConfig = releaseSigning
      } else {
        val isReleaseTask = gradle.startParameter.taskNames.any { it.contains("Release", ignoreCase = true) }
        if (isReleaseTask) {
          throw GradleException("Release signing requires keystore.properties (never falls back to debug). See docs/RELEASE_SIGNING.md.")
        }
      }
      proguardFiles(getDefaultProguardFile("proguard-android-optimize.txt"), "proguard-rules.pro")
      buildConfigField("String", "BASE_URL", "\"https://cyberraksha-backend.onrender.com\"")
    }
  }
  compileOptions {
    sourceCompatibility = JavaVersion.VERSION_17
    targetCompatibility = JavaVersion.VERSION_17
  }
  buildFeatures {
    compose = true
    buildConfig = true
    aidl = false
    shaders = false
  }

  packaging {
    resources {
      excludes += "/META-INF/{AL2.0,LGPL2.1}"
    }
  }
}

kotlin {
  jvmToolchain(17)
}

dependencies {
  val composeBom = platform(libs.androidx.compose.bom)
  implementation(composeBom)
  androidTestImplementation(composeBom)

  // Core Android dependencies
  implementation(libs.androidx.core.ktx)
  implementation(libs.androidx.lifecycle.runtime.ktx)
  implementation(libs.androidx.activity.compose)
  implementation(libs.androidx.splashscreen)

  // Arch Components
  implementation(libs.androidx.lifecycle.runtime.compose)
  implementation(libs.androidx.lifecycle.viewmodel.compose)

  // Compose UI
  implementation(libs.androidx.compose.ui)
  implementation(libs.androidx.compose.ui.tooling.preview)
  implementation(libs.androidx.compose.material3)
  implementation(libs.androidx.compose.material.icons.extended)
  debugImplementation(libs.androidx.compose.ui.tooling)

  // Navigation
  implementation(libs.androidx.navigation.compose)
  implementation(libs.androidx.navigation3.ui)
  implementation(libs.androidx.navigation3.runtime)
  implementation(libs.androidx.lifecycle.viewmodel.navigation3)

  // Network - Retrofit + OkHttp
  implementation(libs.retrofit.core)
  implementation(libs.retrofit.converter.gson)
  implementation(libs.okhttp.core)
  implementation(libs.okhttp.logging)

  // Room Database
  implementation(libs.room.runtime)
  implementation(libs.room.ktx)
  ksp(libs.room.compiler)

  // WorkManager
  implementation(libs.workmanager)

  // DataStore Preferences
  implementation(libs.datastore.preferences)

  // Kotlin Serialization
  implementation(libs.kotlinx.serialization.json)

  // Coroutines
  implementation(libs.kotlinx.coroutines.android)

  // Lean unbundled Google Play Services ML Kit for Screenshot OCR & QR decoding
  implementation("com.google.android.gms:play-services-mlkit-text-recognition:19.0.1")
  implementation("com.google.android.gms:play-services-mlkit-barcode-scanning:18.3.1")

  // Unit Tests
  testImplementation(libs.junit)
  testImplementation(libs.kotlinx.coroutines.test)
  testImplementation(libs.mockk)
  testImplementation(libs.truth)
  testImplementation(libs.arch.testing)
  testImplementation(libs.mockwebserver)
  testImplementation(libs.room.testing)

  // Instrumented Tests
  androidTestImplementation(libs.androidx.test.core)
  androidTestImplementation(libs.androidx.test.ext.junit)
  androidTestImplementation(libs.androidx.test.runner)
  androidTestImplementation(libs.androidx.test.espresso.core)
  androidTestImplementation(libs.androidx.compose.ui.test.junit4)
  androidTestImplementation(libs.workmanager.testing)
  debugImplementation(libs.androidx.compose.ui.test.manifest)
}

tasks.withType<Test> {
  doNotTrackState("Avoid OneDrive file lock / snapshot conflict on Windows")
}

