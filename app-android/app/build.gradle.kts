plugins {
    id("com.android.application")
}

// المفتاح مش في الريبو. الـ CI بيحط مساره وكلمات السر في متغيرات بيئة من أسرار الريبو.
fun envOrNull(name: String): String? = System.getenv(name)?.takeIf { it.isNotBlank() }

android {
    namespace = "eg.meshoabed.maloma"
    compileSdk = 35

    defaultConfig {
        applicationId = "eg.meshoabed.maloma"
        minSdk = 24
        targetSdk = 35
        versionCode = 22
        versionName = "2.9"
        testInstrumentationRunner = "androidx.test.runner.AndroidJUnitRunner"
    }

    signingConfigs {
        create("release") {
            val storePath = envOrNull("MALOMA_STORE_FILE")
            if (storePath != null) {
                storeFile = file(storePath)
                storePassword = envOrNull("MALOMA_STORE_PASSWORD")
                keyAlias = envOrNull("MALOMA_KEY_ALIAS")
                keyPassword = envOrNull("MALOMA_KEY_PASSWORD")
            }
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

    testOptions {
        unitTests.isIncludeAndroidResources = true
        unitTests.all {
            it.testLogging {
                events("passed", "failed", "skipped")
            }
        }
    }
}

dependencies {
    testImplementation("junit:junit:4.13.2")
    testImplementation("org.robolectric:robolectric:4.14.1")
    androidTestImplementation("androidx.test:runner:1.6.2")
    androidTestImplementation("androidx.test:rules:1.6.1")
    androidTestImplementation("androidx.test.ext:junit:1.2.1")
}

// كل بناء release بيشغّل اختبارات الوحدة الأول (المشاركة والتحميل)
tasks.whenTaskAdded {
    if (name == "assembleRelease") {
        dependsOn("testReleaseUnitTest")
    }
}

// واختبار الحفظ على جهاز أندرويد بيتجمّع كمان، عشان ما يبقاش كود مش بيتصرّف
tasks.whenTaskAdded {
    if (name == "assembleRelease") {
        dependsOn("assembleDebugAndroidTest")
    }
}
