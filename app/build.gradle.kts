plugins {
    id("com.android.application")
    id("org.jetbrains.kotlin.android")
    id("org.jetbrains.kotlin.plugin.compose")
}

val appVersionName = "0.2.0"
val appVersionCode = 2

base { archivesName.set("Narra.Cleaner-$appVersionName") }

android {
    namespace = "com.example.cleaner"
    compileSdk = 35
    defaultConfig {
        applicationId = "com.example.cleaner"
        minSdk = 30          // Android 11+（ワイヤレスデバッグでShizukuを起動できる）
        targetSdk = 35
        versionCode = appVersionCode
        versionName = appVersionName
    }
    buildFeatures { compose = true; aidl = true; buildConfig = true }
    compileOptions {
        sourceCompatibility = JavaVersion.VERSION_17
        targetCompatibility = JavaVersion.VERSION_17
    }
    kotlinOptions { jvmTarget = "17" }
}

dependencies {
    val shizuku = "13.1.5"
    implementation("dev.rikka.shizuku:api:$shizuku")
    implementation("dev.rikka.shizuku:provider:$shizuku")
    implementation(platform("androidx.compose:compose-bom:2024.09.00"))
    implementation("androidx.activity:activity-compose:1.9.2")
    implementation("androidx.core:core-ktx:1.13.1")
    implementation("androidx.compose.material3:material3")
    implementation("androidx.lifecycle:lifecycle-runtime-ktx:2.8.6")
}
