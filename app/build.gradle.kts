plugins {
    alias(libs.plugins.android.application)
    alias(libs.plugins.kotlin.android)
    alias(libs.plugins.kotlin.compose)
    alias(libs.plugins.hilt.android)
    alias(libs.plugins.ksp)
}

android {
    namespace = "com.ironfocus.app"
    compileSdk = 35

    defaultConfig {
        applicationId = "com.ironfocus.app"
        minSdk = 28
        targetSdk = 35
        versionCode = 3
        versionName = "1.0.2"

        testInstrumentationRunner = "androidx.test.runner.AndroidJUnitRunner"
        vectorDrawables {
            useSupportLibrary = true
        }
    }

    base {
        archivesName.set("IronFocus")
    }

    signingConfigs {
        create("release") {
            storeFile = file("ironfocus.jks")
            storePassword = "IronFocus#2026Release"
            keyAlias = "ironfocus"
            keyPassword = "IronFocus#2026Release"
        }
    }

    buildTypes {
        release {
            isMinifyEnabled = false
            isShrinkResources = false
            signingConfig = signingConfigs.getByName("release")
            proguardFiles(
                getDefaultProguardFile("proguard-android-optimize.txt"),
                "proguard-rules.pro"
            )
        }
        debug {
            applicationIdSuffix = ""
            isDebuggable = true
        }
    }

    splits {
        abi {
            isEnable = false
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

ksp {
    arg("room.schemaLocation", "$projectDir/schemas")
}

dependencies {
    implementation(libs.androidx.core.ktx)
    implementation(libs.androidx.lifecycle.runtime.ktx)
    implementation(libs.androidx.lifecycle.runtime.compose)
    implementation(libs.androidx.lifecycle.viewmodel.compose)
    implementation(libs.androidx.lifecycle.service)
    implementation(libs.androidx.savedstate.ktx)
    implementation(libs.androidx.activity.compose)

    implementation(platform(libs.androidx.compose.bom))
    implementation(libs.androidx.ui)
    implementation(libs.androidx.ui.graphics)
    implementation(libs.androidx.ui.tooling.preview)
    implementation(libs.androidx.material3)
    implementation(libs.androidx.material.icons.extended)
    debugImplementation(libs.androidx.ui.tooling)

    implementation(libs.androidx.navigation.compose)
    implementation(libs.androidx.room.runtime)
    implementation(libs.androidx.room.ktx)
    ksp(libs.androidx.room.compiler)

    implementation(libs.androidx.datastore.preferences)
    implementation(libs.hilt.android)
    ksp(libs.hilt.compiler)
    implementation(libs.androidx.hilt.navigation.compose)
    implementation(libs.kotlinx.coroutines.android)
}

afterEvaluate {
    tasks.named("assembleRelease") {
        doLast {
            val releaseDir = layout.buildDirectory.dir("outputs/apk/release").get().asFile
            val targetApk = File(releaseDir, "IronFocus.apk")
            val candidate = releaseDir.listFiles()
                ?.firstOrNull { it.isFile && it.extension == "apk" && it.name != "IronFocus.apk" }
            if (candidate != null && candidate.exists()) {
                candidate.copyTo(targetApk, overwrite = true)
            }
            if (targetApk.exists()) {
                println("IronFocus Release APK generated: ${targetApk.absolutePath} (${targetApk.length()} bytes)")
            }
        }
    }

    tasks.named("assembleDebug") {
        doLast {
            val debugDir = layout.buildDirectory.dir("outputs/apk/debug").get().asFile
            val targetApk = File(debugDir, "IronFocus-debug.apk")
            val candidate = debugDir.listFiles()
                ?.firstOrNull { it.isFile && it.extension == "apk" && it.name != "IronFocus-debug.apk" }
            if (candidate != null && candidate.exists()) {
                candidate.copyTo(targetApk, overwrite = true)
            }
            if (targetApk.exists()) {
                println("IronFocus Debug APK generated: ${targetApk.absolutePath} (${targetApk.length()} bytes)")
            }
        }
    }
}
