plugins {
    alias(libs.plugins.android.application)
    alias(libs.plugins.kotlin.compose)
}

// Version comes from gradle.properties, or from CI env (tag builds).
val appVersionName = System.getenv("APP_VERSION")?.takeIf { it.isNotBlank() }
    ?: providers.gradleProperty("appVersion").get()
val appVersionCode = System.getenv("APP_VERSION_CODE")?.toIntOrNull()
    ?: providers.gradleProperty("appVersionCode").get().toInt()

// Release signing is injected by CI from GitHub Secrets. Locally, a release
// build without these env vars stays unsigned instead of using a debug key.
val keystorePath = System.getenv("KEYSTORE_PATH")?.takeIf { it.isNotBlank() }
val hasReleaseSigning = keystorePath != null && file(keystorePath).exists()

android {
    namespace = "app.mb.account"
    compileSdk {
        version = if (providers.gradleProperty("compileApi36").orNull == "true") {
            release(36)
        } else release(37) {
            minorApiLevel = 1
        }
    }
    buildToolsVersion = "36.0.0"

    defaultConfig {
        applicationId = "app.mb.account"
        buildConfigField("boolean", "SHOW_DUAL_ACCOUNT_TEST", "false")
        minSdk = 26
        targetSdk = 36
        versionCode = appVersionCode
        versionName = appVersionName
        vectorDrawables.useSupportLibrary = true
    }

    signingConfigs {
        getByName("debug") {
            enableV1Signing = true
            enableV2Signing = true
        }

        if (hasReleaseSigning) {
            create("release") {
                storeFile = file(keystorePath!!)
                storePassword = System.getenv("KEYSTORE_PASSWORD")
                keyAlias = System.getenv("KEY_ALIAS")
                keyPassword = System.getenv("KEY_PASSWORD")
                enableV1Signing = false
                enableV2Signing = true
                enableV3Signing = true
                enableV4Signing = true
            }
        }
    }

    buildTypes {
        release {
            isMinifyEnabled = true
            isShrinkResources = true
            isDebuggable = false
            proguardFiles(
                getDefaultProguardFile("proguard-android-optimize.txt"),
                "proguard-rules.pro",
            )
            if (hasReleaseSigning) {
                signingConfig = signingConfigs.getByName("release")
            }
        }
        val releaseType = getByName("release")
        for (variantName in listOf("feasibilityRelease", "feasibilitySuffixRelease")) {
            create(variantName) {
                initWith(releaseType)
                signingConfig = signingConfigs.getByName("debug")
                matchingFallbacks += "release"
                buildConfigField("boolean", "SHOW_DUAL_ACCOUNT_TEST", "true")
                if (variantName == "feasibilitySuffixRelease") {
                    applicationIdSuffix = ".feas"
                }
            }
        }
        debug {
            buildConfigField("boolean", "SHOW_DUAL_ACCOUNT_TEST", "true")
            isMinifyEnabled = false
            applicationIdSuffix = ".debug"
            versionNameSuffix = "-debug"
        }
    }

    // Per-ABI APKs (armeabi-v7a, arm64-v8a, x86, x86_64) plus a universal
    // APK that installs anywhere. The AAB stays a single bundle.
    // Disabled for the AAB build (-PabiSplits=false): AGP cannot build an
    // app bundle while multiple APK splits are enabled.
    splits {
        abi {
            isEnable = providers.gradleProperty("abiSplits")
                .map { it.toBoolean() }.getOrElse(true)
            reset()
            include("armeabi-v7a", "arm64-v8a", "x86", "x86_64")
            isUniversalApk = true
        }
    }

    compileOptions {
        sourceCompatibility = JavaVersion.VERSION_17
        targetCompatibility = JavaVersion.VERSION_17
        isCoreLibraryDesugaringEnabled = false
    }

    buildFeatures {
        compose = true
        buildConfig = true
    }

    packaging {
        resources {
            excludes += setOf(
                "/META-INF/{AL2.0,LGPL2.1}",
                "/META-INF/DEPENDENCIES",
                "/META-INF/LICENSE*",
                "/META-INF/NOTICE*",
                "META-INF/*.kotlin_module",
                "kotlin/**",
                "DebugProbesKt.bin",
            )
        }
    }

    lint {
        abortOnError = false
        checkReleaseBuilds = false
    }
}

kotlin {
    compilerOptions {
        allWarningsAsErrors.set(true)
        optIn.add("androidx.compose.material3.ExperimentalMaterial3Api")
        optIn.add("androidx.compose.material3.ExperimentalMaterial3ExpressiveApi")
        optIn.add("androidx.compose.foundation.ExperimentalFoundationApi")
        freeCompilerArgs.addAll("-Xskip-metadata-version-check")
    }
}

dependencies {
    implementation(libs.androidx.core.ktx)
    implementation(libs.androidx.activity.compose)
    implementation(platform(libs.androidx.compose.bom))
    implementation(libs.androidx.compose.ui)
    implementation(libs.androidx.compose.ui.graphics)
    implementation(libs.androidx.compose.material3)
    implementation(libs.androidx.compose.material.icons.extended)
    implementation(libs.androidx.webkit)
    implementation(libs.androidx.datastore.preferences)

    testImplementation(libs.junit)
}


androidComponents {
    onVariants { variant ->
        variant.outputs.forEach { output ->
            val abi = output.filters
                .firstOrNull {
                    it.filterType ==
                        com.android.build.api.variant.FilterConfiguration.FilterType.ABI
                }
                ?.identifier
            val abiOffset = when (abi) {
                "armeabi-v7a" -> 1
                "arm64-v8a" -> 2
                "x86" -> 3
                "x86_64" -> 4
                else -> 0 // universal
            }
            output.versionCode.set(appVersionCode * 10 + abiOffset)
        }
    }
}
