plugins {
    id("com.android.application")
    id("org.jetbrains.kotlin.android")
}

android {
    namespace = "com.zeroshield.browser"
    compileSdk = 35

    defaultConfig {
        applicationId = "com.zeroshield.browser"
        minSdk = 26
        targetSdk = 35
        versionCode = 13
        versionName = "2.1.0"
    }

    // Signing is optional and comes from the environment, so the repo carries
    // no keystore path or credentials. Without these variables, builds fall
    // back to the standard Android debug key.
    //   ZEROSHIELD_KEYSTORE, ZEROSHIELD_STORE_PASSWORD,
    //   ZEROSHIELD_KEY_ALIAS, ZEROSHIELD_KEY_PASSWORD
    signingConfigs {
        create("shared") {
            val ksPath = System.getenv("ZEROSHIELD_KEYSTORE")
            if (!ksPath.isNullOrBlank()) {
                storeFile = file(ksPath)
                storePassword = System.getenv("ZEROSHIELD_STORE_PASSWORD") ?: ""
                keyAlias = System.getenv("ZEROSHIELD_KEY_ALIAS") ?: ""
                keyPassword = System.getenv("ZEROSHIELD_KEY_PASSWORD") ?: ""
            }
        }
    }

    buildTypes {
        release {
            isMinifyEnabled = true
            isShrinkResources = true
            if (!System.getenv("ZEROSHIELD_KEYSTORE").isNullOrBlank()) {
                signingConfig = signingConfigs.getByName("shared")
            }
            proguardFiles(
                getDefaultProguardFile("proguard-android-optimize.txt"),
                "proguard-rules.pro"
            )
        }
        debug {
            isMinifyEnabled = false
            if (!System.getenv("ZEROSHIELD_KEYSTORE").isNullOrBlank()) {
                signingConfig = signingConfigs.getByName("shared")
            }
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
        viewBinding = true
    }
}

dependencies {
    implementation("androidx.core:core-ktx:1.15.0")
    implementation("androidx.appcompat:appcompat:1.7.0")
    implementation("com.google.android.material:material:1.12.0")
    implementation("androidx.webkit:webkit:1.12.1")
}
