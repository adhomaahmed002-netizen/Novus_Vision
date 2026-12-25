plugins {
    id("com.android.application")
    id("org.jetbrains.kotlin.android")
}
android {
    namespace = "com.novusvision.atlas"
    compileSdk = 35
    defaultConfig {
        applicationId = "com.novusvision.atlas"
        minSdk = 23
        targetSdk = 30
        versionCode = 71
        versionName = "71.0"
    }
    compileOptions {
        sourceCompatibility = JavaVersion.VERSION_17
        targetCompatibility = JavaVersion.VERSION_17
    }
    kotlinOptions {
        jvmTarget = "17"
    }
}
