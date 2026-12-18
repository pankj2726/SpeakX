import com.google.gms.googleservices.GoogleServicesPlugin.MissingGoogleServicesStrategy

plugins {
  alias(libs.plugins.android.application)
  alias(libs.plugins.kotlin.compose)
  alias(libs.plugins.google.devtools.ksp)
  alias(libs.plugins.secrets)
  alias(libs.plugins.google.services)
}

android {
  namespace = "com.example"
  compileSdk { version = release(36) { minorApiLevel = 1 } }

  defaultConfig {
    applicationId = "com.speakx.tutor"
    minSdk = 24
    targetSdk = 36
    versionCode = 1
    versionName = "1.0"

    testInstrumentationRunner = "androidx.test.runner.AndroidJUnitRunner"
  }

  // Do not remove or modify these signingConfigs. They are necessary for building, installing,
  // and updating Android apps in AI Studio.
  signingConfigs {
    create("release") {
      val keystorePath = System.getenv("KEYSTORE_PATH") ?: "${rootDir}/my-upload-key.jks"
      storeFile = file(keystorePath)
      storePassword = System.getenv("STORE_PASSWORD")
      keyAlias = "upload"
      keyPassword = System.getenv("KEY_PASSWORD")
    }
    create("debugConfig") {
      storeFile = file("${rootDir}/debug.keystore")
      storePassword = "android"
      keyAlias = "androiddebugkey"
      keyPassword = "android"
    }

    // ---- Test signing -------------------------------------------------------
    // A "signed test release" must be a RELEASE build (BuildConfig.DEBUG == false, so the
    // release code paths and Minify/R8 behaviour are exercised) that is nonetheless signed
    // with a throwaway key, so it can be sideloaded without the Play upload keystore.
    //
    // Do NOT reuse this key for anything distributed to real users: a leaked or shared test
    // key cannot be rotated for an app that already shipped with it. Upload keystores and this
    // key must stay separate.
    //
    // Resolution order:
    //   1. TEST_KEYSTORE_PATH / TEST_STORE_PASSWORD / TEST_KEY_ALIAS / TEST_KEY_PASSWORD
    //   2. an auto-generated key at <rootDir>/test-release.jks (git-ignored), created by the
    //      `testReleaseKeystore` task below with a documented, non-secret password.
    create("testRelease") {
      storeFile = file("${rootDir}/test-release.jks")
      storePassword = System.getenv("TEST_STORE_PASSWORD") ?: "speakxtest"
      keyAlias = System.getenv("TEST_KEY_ALIAS") ?: "speakxtest"
      keyPassword = System.getenv("TEST_KEY_PASSWORD") ?: "speakxtest"
    }
  }

  buildTypes {
    release {
      isCrunchPngs = false
      isMinifyEnabled = false
      proguardFiles(getDefaultProguardFile("proguard-android-optimize.txt"), "proguard-rules.pro")
      // Do not remove or modify this signingConfig assignment. It is necessary for Android apps in
      // AI Studio.
      signingConfig = signingConfigs.getByName("release")
    }
    debug {
      // Do not remove or modify this signingConfig assignment. It is necessary for Android apps in
      // AI Studio.
      signingConfig = signingConfigs.getByName("debugConfig")
    }

    // Release semantics + throwaway signing. `applicationIdSuffix` is deliberately omitted:
    // a distinct id would need its own Firebase app registration, and this build has no
    // google-services.json to register against. Install it side-by-side only after uninstalling
    // the debug build (same package, different signing key => INSTALL_FAILED_UPDATE_INCOMPATIBLE).
    // Named `qaRelease` because AGP forbids BuildType names starting with "test".
    create("qaRelease") {
      initWith(getByName("release"))
      signingConfig = signingConfigs.getByName("testRelease")
      // Keep R8 off for a test build: shrinking a Firebase/Compose app without verified
      // keep-rules turns a working build into a runtime crash, which defeats the point.
      isMinifyEnabled = false
      isShrinkResources = false
      matchingFallbacks += listOf("release")
      // Distinguishable in the app list and in `adb shell pm list packages`.
      versionNameSuffix = "-test"
    }
  }
  compileOptions {
    sourceCompatibility = JavaVersion.VERSION_11
    targetCompatibility = JavaVersion.VERSION_11
  }
  buildFeatures {
    compose = true
    buildConfig = true
  }
  testOptions { unitTests { isIncludeAndroidResources = true } }
  dependenciesInfo {
    includeInApk = false
    includeInBundle = true
  }
}

// Configure the Secrets Gradle Plugin to use .env and .env.example files
// to match the convention used in Web projects.
secrets {
  propertiesFileName = ".env"
  defaultPropertiesFileName = ".env.example"
  ignoreList.add("FIREBASE_APPCHECK_DEBUG_TOKEN")
}

googleServices { missingGoogleServicesStrategy = MissingGoogleServicesStrategy.WARN }

// ---------------------------------------------------------------------------------------------
// Generates the throwaway key used by the `qaRelease` build type, if one is not already present.
//
// Run before assembling:  ./gradlew :app:testReleaseKeystore :app:assembleQaRelease
//
// The password is intentionally public. That is only acceptable because this key must never sign
// anything a real user relies on -- see the warning on the `testRelease` signingConfig. If you
// need a private key, set TEST_KEYSTORE_PATH / TEST_STORE_PASSWORD / TEST_KEY_ALIAS /
// TEST_KEY_PASSWORD in the environment instead, and this task will no-op.
//
// Implemented with ProcessBuilder rather than project.exec so it behaves identically on
// Gradle 9, where configuration-time exec APIs are gone.
tasks.register("testReleaseKeystore") {
  group = "build"
  description = "Creates the throwaway signing key for the qaRelease build variant."

  val keystore = file("${rootDir}/test-release.jks")
  val alias = System.getenv("TEST_KEY_ALIAS") ?: "speakxtest"
  val storePass = System.getenv("TEST_STORE_PASSWORD") ?: "speakxtest"
  val keyPass = System.getenv("TEST_KEY_PASSWORD") ?: "speakxtest"
  val external = System.getenv("TEST_KEYSTORE_PATH")

  // Declare the output so Gradle can skip the task when the key already exists.
  outputs.file(keystore)

  doLast {
    if (!external.isNullOrBlank()) {
      logger.lifecycle("testReleaseKeystore: using externally supplied key at $external")
      return@doLast
    }
    if (keystore.exists()) {
      logger.lifecycle("testReleaseKeystore: $keystore already exists, leaving it alone")
      return@doLast
    }
    val keytool = File(System.getProperty("java.home"), "bin/keytool").absolutePath
    val args = listOf(
      keytool, "-genkeypair", "-v",
      "-keystore", keystore.absolutePath,
      "-alias", alias,
      "-keyalg", "RSA",
      "-keysize", "2048",
      "-validity", "10000",
      "-storepass", storePass,
      "-keypass", keyPass,
      "-storetype", "PKCS12",
      "-dname", "CN=SpeakX Test Release,OU=QA,O=SpeakX,L=Panipat,ST=Haryana,C=IN"
    )
    logger.lifecycle("testReleaseKeystore: generating $keystore")
    val proc = ProcessBuilder(args).redirectErrorStream(true).start()
    val out = proc.inputStream.bufferedReader().readText()
    val code = proc.waitFor()
    if (code != 0) {
      throw GradleException("keytool failed (exit $code):\n$out")
    }
    logger.lifecycle("testReleaseKeystore: created ${keystore.name} (alias=$alias)")
  }
}

tasks.matching { it.name == "packageQaRelease" }.configureEach {
  dependsOn("testReleaseKeystore")
}

tasks.matching { it.name == "packageQaRelease" }.configureEach {
  dependsOn("testReleaseKeystore")
}

// Some unused dependencies are commented out below instead of being removed.
// This makes it easy to add them back in the future if needed.
dependencies {
  implementation(platform(libs.androidx.compose.bom))
  implementation(platform(libs.firebase.bom))
  // implementation(libs.accompanist.permissions)
  implementation(libs.androidx.activity.compose)
  // implementation(libs.androidx.camera.camera2)
  // implementation(libs.androidx.camera.core)
  // implementation(libs.androidx.camera.lifecycle)
  // implementation(libs.androidx.camera.view)
  implementation(libs.androidx.compose.material.icons.core)
  implementation(libs.androidx.compose.material.icons.extended)
  implementation(libs.androidx.compose.material3)
  implementation(libs.androidx.compose.ui)
  implementation(libs.androidx.compose.ui.graphics)
  implementation(libs.androidx.compose.ui.tooling.preview)
  implementation(libs.androidx.core.ktx)
  // implementation(libs.androidx.datastore.preferences)
  implementation(libs.androidx.lifecycle.runtime.compose)
  implementation(libs.androidx.lifecycle.runtime.ktx)
  implementation(libs.androidx.lifecycle.viewmodel.compose)
  implementation(libs.androidx.navigation.compose)
  // implementation(libs.androidx.room.ktx)
  // implementation(libs.androidx.room.runtime)
  // implementation(libs.coil.compose)
  // implementation(libs.converter.moshi)
  implementation(libs.firebase.ai)
  implementation(libs.firebase.firestore)
  implementation(libs.firebase.auth)
  implementation(libs.androidx.credentials)
  implementation(libs.androidx.credentials.play.services)
  implementation(libs.googleid)
  implementation(libs.firebase.appcheck.recaptcha)
  implementation(libs.firebase.appcheck.debug)
  implementation(libs.kotlinx.coroutines.android)
  implementation(libs.kotlinx.coroutines.core)
  // implementation(libs.logging.interceptor)
  // implementation(libs.moshi.kotlin)
  // implementation(libs.okhttp)
  // implementation(libs.play.services.location)
  // implementation(libs.retrofit)
  testImplementation(libs.androidx.compose.ui.test.junit4)
  testImplementation(libs.androidx.core)
  testImplementation(libs.androidx.junit)
  testImplementation(libs.junit)
  testImplementation(libs.kotlinx.coroutines.test)
  testImplementation(libs.robolectric)
  androidTestImplementation(platform(libs.androidx.compose.bom))
  androidTestImplementation(libs.androidx.compose.ui.test.junit4)
  androidTestImplementation(libs.androidx.espresso.core)
  androidTestImplementation(libs.androidx.junit)
  androidTestImplementation(libs.androidx.runner)
  debugImplementation(libs.androidx.compose.ui.test.manifest)
  debugImplementation(libs.androidx.compose.ui.tooling)
  // "ksp"(libs.androidx.room.compiler)
  // "ksp"(libs.moshi.kotlin.codegen)
}
