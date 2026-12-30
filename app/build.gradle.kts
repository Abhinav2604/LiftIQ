import java.util.Properties

plugins {
  alias(libs.plugins.android.application)
  alias(libs.plugins.compose.compiler)
  alias(libs.plugins.kotlin.serialization)
  alias(libs.plugins.ksp)
}

android {
  namespace = "com.healthapp.liftiq"
  compileSdk = 36
  val configuredVersionCode =
    (project.findProperty("liftiqVersionCode") as String?)?.trim()?.toIntOrNull() ?: 1
  val configuredVersionName =
    (project.findProperty("liftiqVersionName") as String?)?.trim()?.takeIf { it.isNotEmpty() } ?: "1.0"

  defaultConfig {
    applicationId = "io.github.abhinav2604.liftiq"
    minSdk = 26
    targetSdk = 36
    versionCode = configuredVersionCode
    versionName = configuredVersionName
  }

  val keystorePropertiesFile = rootProject.file("keystore.properties")
  val keystoreProperties = Properties()
  var hasReleaseSigning = false
  if (keystorePropertiesFile.exists()) {
    keystorePropertiesFile.inputStream().use { keystoreProperties.load(it) }
    val storeFilePath = keystoreProperties.getProperty("storeFile")?.trim().orEmpty()
    val storePasswordValue = keystoreProperties.getProperty("storePassword")?.trim().orEmpty()
    val keyAliasValue = keystoreProperties.getProperty("keyAlias")?.trim().orEmpty()
    val keyPasswordValue = keystoreProperties.getProperty("keyPassword")?.trim().orEmpty()
    val resolvedStoreFile = if (storeFilePath.isNotEmpty()) rootProject.file(storeFilePath) else null
    if (
      resolvedStoreFile == null ||
      !resolvedStoreFile.exists() ||
      storePasswordValue.isEmpty() ||
      keyAliasValue.isEmpty() ||
      keyPasswordValue.isEmpty()
    ) {
      throw GradleException(
        "Invalid keystore.properties: verify storeFile ('${storeFilePath}') exists and storePassword, keyAlias, keyPassword are non-empty."
      )
    }
    signingConfigs {
      create("release") {
        storeFile = resolvedStoreFile
        storePassword = storePasswordValue
        keyAlias = keyAliasValue
        keyPassword = keyPasswordValue
      }
    }
    hasReleaseSigning = true
  }

  buildTypes {
    release {
      isMinifyEnabled = true
      isShrinkResources = true
      ndk {
        debugSymbolLevel = "SYMBOL_TABLE"
      }
      proguardFiles(getDefaultProguardFile("proguard-android-optimize.txt"), "proguard-rules.pro")
      if (hasReleaseSigning) {
        signingConfig = signingConfigs.getByName("release")
      }
    }
  }
  compileOptions {
    sourceCompatibility = JavaVersion.VERSION_17
    targetCompatibility = JavaVersion.VERSION_17
  }
  buildFeatures {
    compose = true
    aidl = false
    buildConfig = false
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

ksp {
  arg("room.schemaLocation", "$projectDir/schemas")
}

dependencies {
  val composeBom = platform(libs.androidx.compose.bom)
  implementation(composeBom)
  androidTestImplementation(composeBom)

  // Core Android dependencies
  implementation(libs.androidx.core.ktx)
  implementation(libs.androidx.lifecycle.runtime.ktx)
  implementation(libs.androidx.activity.compose)

  // Arch Components
  implementation(libs.androidx.lifecycle.runtime.compose)
  implementation(libs.androidx.lifecycle.viewmodel.compose)

  // Compose
  implementation(libs.androidx.compose.ui)
  implementation(libs.androidx.compose.ui.tooling.preview)
  implementation(libs.androidx.compose.material3)
  implementation(libs.androidx.compose.material.icons.extended)
  // Tooling
  debugImplementation(libs.androidx.compose.ui.tooling)
  // Instrumented tests
  androidTestImplementation(libs.androidx.compose.ui.test.junit4)
  debugImplementation(libs.androidx.compose.ui.test.manifest)

  // Local tests: jUnit, coroutines, Android runner
  testImplementation(libs.junit)
  testImplementation(libs.kotlinx.coroutines.test)

  // Instrumented tests: jUnit rules and runners
  androidTestImplementation(libs.androidx.test.core)
  androidTestImplementation(libs.androidx.test.ext.junit)
  androidTestImplementation(libs.androidx.test.runner)
  androidTestImplementation(libs.androidx.test.espresso.core)

  // Health Connect
  implementation(libs.androidx.health.connect.client)

  // On-device AI (ML Kit GenAI Prompt API)
  implementation(libs.google.mlkit.genai.prompt)

  // Local persistence (Room)
  implementation(libs.androidx.room.runtime)
  implementation(libs.androidx.room.ktx)
  ksp(libs.androidx.room.compiler)

  // JSON export / import of user data
  implementation(libs.kotlinx.serialization.json)
}
