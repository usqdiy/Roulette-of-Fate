plugins {
  alias(libs.plugins.android.application)
  alias(libs.plugins.kotlin.compose)
  alias(libs.plugins.google.devtools.ksp)
}

val buildNumber = (System.getenv("BUILD_NUMBER") ?: "1").toInt()

android {
  namespace = "com.example"
  compileSdk { version = release(37) { minorApiLevel = 0 } }

  defaultConfig {
    applicationId = "com.usqdiy.fateroulette"
    minSdk = 24
    targetSdk = 37
    versionCode = buildNumber
    versionName = "1.0.$buildNumber"
  }

  // 모든 빌드를 같은 키로 서명해야 새 APK를 기존 앱 위에 업데이트로 설치할 수 있다.
  // 환경 변수(GitHub Secrets)가 있으면 그 키를 쓰고, 없으면 개인 설치용 키를 쓴다.
  signingConfigs {
    create("sideload") {
      storeFile = file(System.getenv("KEYSTORE_PATH") ?: "${rootDir}/signing/sideload.jks")
      storePassword = System.getenv("STORE_PASSWORD") ?: "fateroulette"
      keyAlias = System.getenv("KEY_ALIAS") ?: "sideload"
      keyPassword = System.getenv("KEY_PASSWORD") ?: "fateroulette"
    }
  }

  buildTypes {
    release {
      isMinifyEnabled = true
      isShrinkResources = true
      proguardFiles(getDefaultProguardFile("proguard-android-optimize.txt"), "proguard-rules.pro")
      signingConfig = signingConfigs.getByName("sideload")
    }
    debug { signingConfig = signingConfigs.getByName("sideload") }
  }
  compileOptions {
    sourceCompatibility = JavaVersion.VERSION_11
    targetCompatibility = JavaVersion.VERSION_11
  }
  buildFeatures { compose = true }
  testOptions { unitTests { isIncludeAndroidResources = true } }
  dependenciesInfo {
    includeInApk = false
    includeInBundle = false
  }
}

dependencies {
  implementation(platform(libs.androidx.compose.bom))
  implementation(libs.androidx.activity.compose)
  implementation(libs.androidx.compose.material.icons.core)
  implementation(libs.androidx.compose.material.icons.extended)
  implementation(libs.androidx.compose.material3)
  implementation(libs.androidx.compose.ui)
  implementation(libs.androidx.compose.ui.graphics)
  implementation(libs.androidx.compose.ui.tooling.preview)
  implementation(libs.androidx.core.ktx)
  implementation(libs.androidx.lifecycle.runtime.compose)
  implementation(libs.androidx.lifecycle.runtime.ktx)
  implementation(libs.androidx.lifecycle.viewmodel.compose)
  implementation(libs.androidx.navigation.compose)
  implementation(libs.androidx.room.ktx)
  implementation(libs.androidx.room.runtime)
  implementation(libs.kotlinx.coroutines.android)
  implementation(libs.kotlinx.coroutines.core)
  testImplementation(libs.androidx.core)
  testImplementation(libs.androidx.junit)
  testImplementation(libs.junit)
  testImplementation(libs.kotlinx.coroutines.test)
  testImplementation(libs.robolectric)
  debugImplementation(libs.androidx.compose.ui.tooling)
  "ksp"(libs.androidx.room.compiler)
}
