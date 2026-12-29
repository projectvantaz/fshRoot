import java.util.Properties

plugins {
    id("com.android.application")
    id("org.jetbrains.kotlin.android")
}

val localProps = Properties().apply {
    val file = rootProject.file("local.properties")
    if (file.isFile) file.inputStream().use { load(it) }
}

android {
    namespace = "lol.stripes.groot"
    compileSdk = 35

    defaultConfig {
        applicationId = "dev.fsh.app"
        minSdk = 29
        targetSdk = 34
        versionCode = 18
        versionName = "1.17"
        vectorDrawables { useSupportLibrary = true }
    }

    signingConfigs {
        create("release") {
            val store = localProps.getProperty("fsh.storeFile", "")
            if (store.isNotEmpty()) {
                storeFile = file(store)
                storePassword = localProps.getProperty("fsh.storePassword", "")
                keyAlias = localProps.getProperty("fsh.keyAlias", "fsh")
                keyPassword = localProps.getProperty("fsh.keyPassword", "")
            }
        }
    }

    buildTypes {
        debug { isMinifyEnabled = false }
        release {
            isMinifyEnabled = true
            isShrinkResources = true
            proguardFiles(
                getDefaultProguardFile("proguard-android-optimize.txt"),
                "proguard-rules.pro",
            )
            // Signed after injecting exact groot WADB bytecode as classes2.dex
            signingConfig = null
        }
    }

    compileOptions {
        sourceCompatibility = JavaVersion.VERSION_17
        targetCompatibility = JavaVersion.VERSION_17
    }

    kotlinOptions { jvmTarget = "17" }

    buildFeatures { buildConfig = true }

    packaging {
        resources { excludes += "/META-INF/{AL2.0,LGPL2.1}" }
        jniLibs {
            // libgroot_core.so is executed as an adb subprocess from nativeLibraryDir
            useLegacyPackaging = true
            keepDebugSymbols += "**/libgroot_core.so"
            keepDebugSymbols += "**/libgroot_jni.so"
        }
    }

    testOptions {
        unitTests { isIncludeAndroidResources = true }
    }
}

dependencies {
    implementation("org.jetbrains.kotlin:kotlin-stdlib:2.0.21")
    // Compile-only API surface for the exact WADB DEX shipped as classes2.dex
    compileOnly(files("libs/wadb-stubs.jar"))
    testImplementation(files("libs/wadb-stubs.jar"))
    testImplementation("junit:junit:4.13.2")
    testImplementation("org.robolectric:robolectric:4.14.1")
    testImplementation("androidx.test:core:1.6.1")
}
