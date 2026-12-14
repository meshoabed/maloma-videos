plugins {
    id("com.android.application")
}

android {
    namespace = "eg.meshoabed.maloma"
    compileSdk = 35

    defaultConfig {
        applicationId = "eg.meshoabed.maloma"
        minSdk = 24
        targetSdk = 35
        versionCode = 1
        versionName = "1.0"
    }

    signingConfigs {
        create("release") {
            storeFile = file("../keystore/maloma-test.jks")
            storePassword = "maloma2026"
            keyAlias = "maloma"
            keyPassword = "maloma2026"
        }
    }

    buildTypes {
        release {
            isMinifyEnabled = false
            isShrinkResources = false
            signingConfig = signingConfigs.getByName("release")
        }
    }

    compileOptions {
        sourceCompatibility = JavaVersion.VERSION_17
        targetCompatibility = JavaVersion.VERSION_17
    }

    buildFeatures {
        buildConfig = true
    }

    lint {
        abortOnError = false
    }
}
