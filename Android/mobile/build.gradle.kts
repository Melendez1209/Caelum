plugins {
    id("com.android.application")
    id("org.jetbrains.kotlin.plugin.compose")
    id("com.google.devtools.ksp")
    id("org.jetbrains.kotlin.plugin.serialization") version "2.5.0-RC2"
}
android {
    namespace = "com.melendez.caelum"
    compileSdk = 37

    defaultConfig {
        applicationId = "com.melendez.caelum"
        minSdk = 29
        targetSdk = 37
        versionCode = 1
        versionName = "1.0.14"

        testInstrumentationRunner = "androidx.test.runner.AndroidJUnitRunner"
        vectorDrawables {
            useSupportLibrary = true
        }
    }

    buildTypes {
        release {
            isMinifyEnabled = true
            proguardFiles(
                getDefaultProguardFile("proguard-android-optimize.txt"),
                "proguard-rules.pro"
            )
            isShrinkResources = true
        }
        debug {
            isMinifyEnabled = false
            isShrinkResources = false
        }
    }
    buildFeatures {
        compose = true
        buildConfig = true
    }
    composeOptions {
        kotlinCompilerExtensionVersion = "1.5.15"
    }
    packaging {
        resources {
            excludes += "/META-INF/{AL2.0,LGPL2.1}"
        }
    }
}

kotlin {
    jvmToolchain(17)
}

dependencies {

    implementation(libs.androidx.compose.animation)
    implementation(libs.androidx.material3)
    implementation(libs.core.ktx)
    implementation(libs.coil.compose)
    implementation(libs.volley)
    implementation(libs.okhttp)
    implementation(libs.kotlinx.serialization.json)
    implementation(libs.security.crypto)
    implementation(libs.markdown.renderer.m3)
    implementation(libs.material.icons.extended)
    implementation(libs.material)

    implementation(libs.firebase.auth.ktx)
    implementation(libs.firebase.firestore)
    implementation(libs.firebase.messaging.ktx)
    implementation(libs.firebase.analytics)
    implementation(libs.play.services.auth)
    implementation(libs.firebase.ui.auth)
    implementation(libs.play.services.ads)

    implementation(libs.activity.ktx)
    implementation(libs.activity.compose)
    implementation(libs.appcompat)

    implementation(libs.lifecycle.viewmodel.compose)
    implementation(libs.lifecycle.runtime.ktx)
    implementation(libs.lifecycle.runtime.compose)
    implementation(libs.lifecycle.process)
    implementation(libs.androidx.navigation3.ui)
    implementation(libs.androidx.navigation3.runtime)
    implementation(libs.androidx.lifecycle.viewmodel.navigation3)

    implementation(libs.room.runtime)
    implementation(libs.room.ktx)
    ksp(libs.room.compiler)

    implementation(libs.accompanist.swiperefresh)
    implementation(libs.accompanist.pager)
    implementation(libs.accompanist.pager.indicators)

    implementation(libs.vico.compose)
    implementation(libs.vico.compose.m3)

    implementation(platform(libs.compose.bom))
    implementation(libs.ui)
    implementation(libs.animation)
    implementation(libs.ui.graphics)
    implementation(libs.ui.tooling.preview)
    implementation(libs.runtime.livedata)
    implementation(libs.material3)
    implementation(libs.material3.window.size.class1)

    androidTestImplementation(libs.ui.test.junit4)
    androidTestImplementation(platform(libs.compose.bom))
    androidTestImplementation(libs.junit)
    androidTestImplementation(libs.espresso.core)

    debugImplementation(libs.ui.tooling)
    debugImplementation(libs.ui.test.manifest)

    testImplementation(libs.junit)
    testImplementation(libs.mockito.core)
}

// Firebase is not wired up yet: the Google services plugin is only applied when a
// google-services.json matching this application id is present, so a clean checkout builds without
// one. Keep the literal in step with the applicationId in defaultConfig.
val googleServicesFile = file("google-services.json")
val configuredPackage = Regex("\"package_name\"\\s*:\\s*\"([^\"]+)\"")
    .find(googleServicesFile.takeIf { it.isFile }?.readText() ?: "")
    ?.groupValues
    ?.get(1)
if (configuredPackage == "com.melendez.caelum") {
    apply(plugin = "com.google.gms.google-services")
}
