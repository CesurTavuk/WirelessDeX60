plugins {
    id("com.android.application")
}

android {
    namespace = "lt.tvcast.displayreceiver"
    compileSdk = 35

    defaultConfig {
        applicationId = "com.cesurtavuk.wirelessdex60.receiver"
        minSdk = 30
        targetSdk = 34
        versionCode = 3
        versionName = "1.0.2"
    }

    compileOptions {
        sourceCompatibility = JavaVersion.VERSION_17
        targetCompatibility = JavaVersion.VERSION_17
    }
}