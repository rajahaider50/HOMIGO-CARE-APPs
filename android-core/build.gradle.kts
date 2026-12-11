plugins {
  alias(libs.plugins.android.library)
  alias(libs.plugins.kotlin.compose)
}

android {
  namespace = "pk.homigocare.core"
  compileSdk = 36

  defaultConfig {
    minSdk = 24
    consumerProguardFiles("proguard-rules.pro")

    val apiBase = System.getenv("HOMIGO_API_BASE_URL") ?: "https://homigocare-complete-admin.vercel.app/api"
    val dbId = System.getenv("HOMIGO_FIRESTORE_DATABASE_ID") ?: "ai-studio-android-74f5c4af-eda5-42a7-98af-fe58baaba26e"
    val rtdbUrl = System.getenv("HOMIGO_FIREBASE_DATABASE_URL") ?: "https://gen-lang-client-0790075532-default-rtdb.asia-southeast1.firebasedatabase.app"
    buildConfigField("String", "HOMIGO_API_BASE_URL", "\"$apiBase\"")
    buildConfigField("String", "HOMIGO_FIRESTORE_DATABASE_ID", "\"$dbId\"")
    buildConfigField("String", "HOMIGO_FIREBASE_DATABASE_URL", "\"$rtdbUrl\"")
  }

  compileOptions {
    sourceCompatibility = JavaVersion.VERSION_11
    targetCompatibility = JavaVersion.VERSION_11
  }

  buildFeatures {
    compose = true
    buildConfig = true
  }
}

dependencies {
  api(platform(libs.androidx.compose.bom))
  api(platform(libs.firebase.bom))

  api(libs.androidx.core.ktx)
  api(libs.androidx.activity.compose)
  api(libs.androidx.lifecycle.runtime.ktx)
  api(libs.androidx.lifecycle.runtime.compose)
  api(libs.androidx.lifecycle.viewmodel.compose)
  api(libs.androidx.navigation.compose)
  api(libs.androidx.datastore.preferences)
  api(libs.androidx.work.runtime.ktx)
  api(libs.androidx.exifinterface)

  api(libs.androidx.compose.ui)
  api(libs.androidx.compose.ui.graphics)
  api(libs.androidx.compose.ui.tooling.preview)
  api(libs.androidx.compose.material3)
  api(libs.androidx.compose.material.icons.core)
  api(libs.androidx.compose.material.icons.extended)

  api(libs.coil.compose)
  api(libs.okhttp)
  api(libs.logging.interceptor)
  api(libs.kotlinx.coroutines.core)
  api(libs.kotlinx.coroutines.android)

  api(libs.firebase.auth)
  api(libs.firebase.firestore)
  api(libs.firebase.database)
  api(libs.androidx.credentials)
  api(libs.androidx.credentials.play.services)
  api(libs.googleid)

  testImplementation(libs.junit)
  debugApi(libs.androidx.compose.ui.tooling)
}
