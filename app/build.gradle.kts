plugins {
    alias(libs.plugins.android.application)
    alias(libs.plugins.kotlin.android)
    alias(libs.plugins.kotlin.compose)
    alias(libs.plugins.kotlin.serialization)
    alias(libs.plugins.ksp)
    alias(libs.plugins.androidx.room)
}

val isBuildingBundle = gradle.startParameter.taskNames.any {
    it.contains("bundle", ignoreCase = true)
}

android {
    namespace = "com.nimavaziri.noto"
    compileSdk = 35

    defaultConfig {
        applicationId = "com.nimavaziri.noto"
        minSdk = 26
        targetSdk = 35
        versionCode = 200
        versionName = "2.0.0"
        testInstrumentationRunner = "androidx.test.runner.AndroidJUnitRunner"
        vectorDrawables {
            useSupportLibrary = true
        }

        // Myket In-App Billing Config
        val marketApplicationId = "ir.mservices.market"
        val marketBindAddress = "ir.mservices.market.InAppBillingService.BIND"
        manifestPlaceholders["marketApplicationId"] = marketApplicationId
        manifestPlaceholders["marketBindAddress"] = marketBindAddress
        manifestPlaceholders["marketPermission"] = "$marketApplicationId.BILLING"

        buildConfigField(
            "String",
            "IAB_PUBLIC_KEY",
            "\"MIGfMA0GCSqGSIb3DQEBAQUAA4GNADCBiQKBgQCQLOzkqG4iMxkf6zbMufGB+rW9ZdGEIzWzME1g6zfhdDbS2FXZPp5YG9INFmrBrskJ+zP/W/aSZI/+dPnnNcHmVxYayGd8HzThzawyel2udcQsPvMjOjvMCWRWlO70PPN6Y0V6F5gB9bu1mXu4Uz55kIjQvWMZYb0RmpxWrvMYzQIDAQAB\""
        )

        // When building AAB bundles, ensure both 64-bit and 32-bit ABIs (+ emulator ABIs) are packaged.
        if (isBuildingBundle) {
            ndk {
                abiFilters += listOf("arm64-v8a", "armeabi-v7a", "x86_64", "x86")
            }
        }
    }

    flavorDimensions += "connectivity"
    productFlavors {
        create("offline") {
            dimension = "connectivity"
            applicationIdSuffix = ".offline"
            versionNameSuffix = "-offline"
            buildConfigField("boolean", "ONLINE_FEATURES_ENABLED", "false")
            resValue("string", "flavor_label", "Offline")
        }
        create("online") {
            dimension = "connectivity"
            buildConfigField("boolean", "ONLINE_FEATURES_ENABLED", "true")
            resValue("string", "flavor_label", "Online")
        }
    }

    splits {
        abi {
            isEnable = !isBuildingBundle
            reset()
            include("arm64-v8a", "armeabi-v7a", "x86_64", "x86")
            isUniversalApk = true
        }
    }

    bundle {
        abi {
            enableSplit = true
        }
        language {
            // Keep both Persian (fa) and English (en) bundled so in-app switching works offline
            enableSplit = false
        }
    }

    buildTypes {
        debug {
            isMinifyEnabled = false
        }
        release {
            isMinifyEnabled = true
            isShrinkResources = true
            proguardFiles(
                getDefaultProguardFile("proguard-android-optimize.txt"),
                "proguard-rules.pro"
            )

            val keystorePath = System.getenv("NOTO_KEYSTORE_PATH")
            if (!keystorePath.isNullOrBlank() && file(keystorePath).exists()) {
                signingConfigs.create("externalRelease") {
                    storeFile = file(keystorePath)
                    storePassword = System.getenv("NOTO_KEYSTORE_PASSWORD")
                    keyAlias = System.getenv("NOTO_KEY_ALIAS")
                    keyPassword = System.getenv("NOTO_KEY_PASSWORD")
                }.also { signingConfig = it }
            } else {
                signingConfig = signingConfigs.getByName("debug")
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
        compose = true
        buildConfig = true
    }

    packaging {
        resources {
            excludes += "/META-INF/{AL2.0,LGPL2.1}"
        }
    }
}

room {
    schemaDirectory("$projectDir/schemas")
}

ksp {
    arg("room.incremental", "true")
    arg("room.generateKotlin", "true")
}

// Force all dependencies to use the project's Kotlin runtime version
configurations.all {
    resolutionStrategy.eachDependency {
        if (requested.group == "org.jetbrains.kotlin" && requested.name.startsWith("kotlin-stdlib")) {
            useVersion("2.0.21")
        }
    }
}

dependencies {
    implementation(libs.androidx.core.ktx)
    implementation(libs.androidx.appcompat)
    implementation(libs.androidx.activity.compose)
    implementation(platform(libs.androidx.compose.bom))
    implementation(libs.androidx.compose.ui)
    implementation(libs.androidx.compose.ui.graphics)
    implementation(libs.androidx.compose.ui.tooling.preview)
    implementation(libs.androidx.compose.material3)
    implementation(libs.androidx.compose.material.icons)
    implementation(libs.androidx.lifecycle.runtime.ktx)
    implementation(libs.androidx.lifecycle.runtime.compose)
    implementation(libs.androidx.lifecycle.viewmodel.compose)
    implementation(libs.androidx.navigation.compose)
    implementation(libs.androidx.room.runtime)
    implementation(libs.androidx.room.ktx)
    ksp(libs.androidx.room.compiler)
    implementation(libs.androidx.datastore.preferences)
    implementation(libs.androidx.work.runtime.ktx)
    implementation(libs.kotlinx.coroutines.android)
    implementation(libs.kotlinx.serialization.json)

    // Myket In-App Billing SDK (excluding external conflicting kotlin dependencies)
    implementation("ir.myket:billing:2.3") {
        exclude(group = "org.jetbrains.kotlin")
    }

    // Strictly isolated to the 'online' product flavor:
    "onlineImplementation"(libs.androidx.media3.exoplayer)
    "onlineImplementation"(libs.androidx.media3.common)
    "onlineImplementation"(libs.androidx.browser)

    testImplementation(libs.junit)
    testImplementation(libs.kotlinx.coroutines.test)
}
