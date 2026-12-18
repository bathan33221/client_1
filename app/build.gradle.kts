plugins {
    id("com.android.application")
    id("org.jetbrains.kotlin.android")
    id("org.jetbrains.kotlin.plugin.compose")
}

val clientAppName = (project.findProperty("CLIENT_APP_NAME") as? String)
    ?.takeIf { it.isNotBlank() }
    ?: "Gujjar Business"

val clientApiUrl = (project.findProperty("CLIENT_API_BASE_URL") as? String)
    ?.takeIf { it.isNotBlank() }
    ?: "https://your-client-server.enzonic.com"

android {
    namespace = "com.safi.client1"
    compileSdk = 34

    defaultConfig {
        applicationId = "com.safi.client1"
        minSdk = 24
        targetSdk = 34
        versionCode = 1
        versionName = "1.0.0"

        resValue("string", "app_name", Gujjar Business)
        buildConfigField("String", "API_BASE_URL", "\"$clientApiUrl\"")
    }

    buildTypes {
        release {
            isMinifyEnabled = false
            proguardFiles(
                getDefaultProguardFile("proguard-android-optimize.txt"),
                "proguard-rules.pro"
            )
        }
    }

    compileOptions {
        sourceCompatibility = JavaVersion.VERSION_17
        targetCompatibility = JavaVersion.VERSION_17
    }

    kotlinOptions {
        jvmTarget = "17"
    }

    buildFeatures {
        compose = true
        buildConfig = true
    }
}

dependencies {
    val composeBom = platform("androidx.compose:compose-bom:2024.10.00")
    implementation(composeBom)
    implementation("androidx.core:core-ktx:1.13.1")
    implementation("androidx.activity:activity-compose:1.9.3")
    implementation("androidx.compose.ui:ui")
    implementation("androidx.compose.material3:material3")
    implementation("androidx.compose.material:material-icons-extended")
    implementation("com.squareup.okhttp3:okhttp:4.12.0")
    implementation("org.jetbrains.kotlinx:kotlinx-coroutines-android:1.8.1")
}
