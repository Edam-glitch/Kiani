import com.google.gms.googleservices.GoogleServicesPlugin.MissingGoogleServicesStrategy

plugins {
  alias(libs.plugins.android.application)
  alias(libs.plugins.kotlin.compose)
  alias(libs.plugins.google.devtools.ksp)
  alias(libs.plugins.secrets)
  alias(libs.plugins.google.services)
}

// Optional first-party gateway URL only (never credentials). Empty keeps private legacy testing.
val kianiGatewayUrl = providers.environmentVariable("KIANI_AI_GATEWAY_URL").orElse("").get()
require(kianiGatewayUrl.isEmpty() || Regex("https://[A-Za-z0-9.-]+(?::[0-9]{1,5})?/v1/learning/generate").matches(kianiGatewayUrl)) {
  "KIANI_AI_GATEWAY_URL must be an HTTPS first-party generation endpoint."
}

val mochi3dRoot = providers.gradleProperty("kianiMochi3dRoot").orNull?.let(::file)
val arcade3d = providers.gradleProperty("kianiArcade3d").orNull == "true"
if (arcade3d) {
  requireNotNull(mochi3dRoot) { "Arcade requires the shared Godot 4.7.2 host." }
  listOf("obby", "city", "farm", "tycoon", "heist").forEach { game ->
    val pack = mochi3dRoot.resolve("assets/arcade/$game.pck")
    check(pack.isFile && pack.length() > 0) { "Missing arcade pack: $game. Build all five before compiling." }
  }
}

android {
  if (mochi3dRoot != null) {
    sourceSets.getByName("debug").apply {
      kotlin.directories += "src/mochi3d/java"
      manifest.srcFile("src/mochi3d/AndroidManifest.xml")
      assets.directories += mochi3dRoot.resolve("assets").path
    }
  }
  namespace = "com.example"
  compileSdk { version = release(36) { minorApiLevel = 1 } }

  defaultConfig {
    applicationId = "com.aistudio.menti.kxrzpm"
    minSdk = 24
    targetSdk = 36
    versionCode = 1
    versionName = "1.0"
    buildConfigField("String", "KIANI_AI_GATEWAY_URL", "\"$kianiGatewayUrl\"")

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
    // Keep the 32-bit and 64-bit ABIs shipped by the Godot template.
    debug {
      // Do not remove or modify this signingConfig assignment. It is necessary for Android apps in
      // AI Studio.
      signingConfig = signingConfigs.getByName("debugConfig")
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

// Some unused dependencies are commented out below instead of being removed.
// This makes it easy to add them back in the future if needed.
dependencies {
  if (mochi3dRoot != null) {
    check(mochi3dRoot.resolve("godot.aar").isFile && mochi3dRoot.resolve("assets/mochi/mochi.pck").isFile) {
      "Run tools/dev/build-mochi-android-pack.sh before building the Mochi host."
    }
    debugImplementation(files(mochi3dRoot.resolve("godot.aar")))
    debugImplementation("androidx.fragment:fragment:1.5.7")
  }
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
  // Apache-2.0 vector animation runtime; only bundled original JSON.
  implementation("com.airbnb.android:lottie-compose:6.6.7")
  // BSD-2-Clause offline Markdown parser for native learning content.
  implementation("org.commonmark:commonmark:0.24.0")
  implementation(libs.androidx.compose.ui.tooling.preview)
  implementation(libs.androidx.core.ktx)
  implementation(libs.androidx.datastore.preferences)
  implementation(libs.androidx.lifecycle.runtime.compose)
  implementation(libs.androidx.lifecycle.runtime.ktx)
  implementation(libs.androidx.lifecycle.viewmodel.compose)
  implementation(libs.androidx.navigation.compose)
  implementation(libs.androidx.room.ktx)
  implementation(libs.androidx.room.runtime)
  // implementation(libs.coil.compose)
  // implementation(libs.converter.moshi)
  implementation(libs.firebase.ai)
  implementation(libs.firebase.firestore)
  implementation(libs.firebase.auth)
  implementation(libs.androidx.credentials)
  implementation(libs.androidx.credentials.play.services)
  implementation(libs.googleid)
  // Play Integrity attests public builds automatically, without user-generated tokens.
  // Debug provider remains confined to builds marked DEBUG.
  implementation("com.google.firebase:firebase-appcheck-playintegrity")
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
  "ksp"(libs.androidx.room.compiler)
  // "ksp"(libs.moshi.kotlin.codegen)
}

// Robolectric retains Android resources across classes in the same test JVM.
tasks.withType<org.gradle.api.tasks.testing.Test>().configureEach {
  if (System.getenv("KIANI_RETRY_ROBOLECTRIC") == "true") {
    systemProperty("robolectric.dependency.repo.url", "https://maven-central.storage-download.googleapis.com/maven2")
  }
  // Keep application and test frames when Compose throws inside an inline helper.
  testLogging {
    exceptionFormat = org.gradle.api.tasks.testing.logging.TestExceptionFormat.FULL
    showCauses = true
    showStackTraces = true
  }
  maxHeapSize = "2g"
  forkEvery = 40L
  maxParallelForks = 1
}
