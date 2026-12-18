plugins {
    alias(libs.plugins.android.application)
    alias(libs.plugins.kotlin.android)
    alias(libs.plugins.kotlin.compose)
    alias(libs.plugins.kotlin.kapt)
    alias(libs.plugins.hilt.android)

    alias(libs.plugins.kotlin.serialization)
    alias(libs.plugins.google.services)
    jacoco
}

android {
    namespace = "com.primortex.color"
    compileSdk {
        version = release(36)
    }

    defaultConfig {
        applicationId = "com.primortex.color"
        minSdk = 26
        targetSdk = 36
        // Google Play already has the codes 1 to 5 and 7 to 9.
        // A release script can give a higher code: ./gradlew bundleRelease -PversionCode=11
        versionCode = (findProperty("versionCode") as String?)?.toInt() ?: 11
        versionName = "1.2.0"

        testInstrumentationRunner = "androidx.test.runner.AndroidJUnitRunner"
    }

    signingConfigs {
        create("release") {
            storeFile = providers.environmentVariable("KEYSTORE_PATH")
                .orNull
                ?.let { file(it) }
            storePassword = providers.environmentVariable("KEYSTORE_PASSWORD").orNull
            keyAlias = "key0"
            keyPassword = providers.environmentVariable("KEY_PASSWORD").orNull
        }
    }

    buildTypes {
        release {
            isMinifyEnabled = true
            proguardFiles(
                getDefaultProguardFile("proguard-android-optimize.txt"),
                "proguard-rules.pro"
            )
            signingConfig = signingConfigs.getByName("release")
        }
        // Coverage of the unit tests: ./gradlew :app:createDebugUnitTestCoverageReport,
        // then python scripts/test/coverage.py. See docs/test-plan.md.
        debug {
            enableUnitTestCoverage = true
            // Coverage of the device tests only when asked (-PdeviceCoverage=true): it changes the
            // debug APK, which the store screenshot scripts also use.
            enableAndroidTestCoverage = findProperty("deviceCoverage") == "true"
        }
    }
    compileOptions {
        sourceCompatibility = JavaVersion.VERSION_11
        targetCompatibility = JavaVersion.VERSION_11
    }
    kotlinOptions {
        jvmTarget = "11"
    }
    buildFeatures {
        compose = true
    }
    testOptions {
        unitTests.isIncludeAndroidResources = true
        // Device tests: no animations, so a screen is ready when Compose is idle.
        animationsDisabled = true
    }
    androidResources {
        generateLocaleConfig = true
    }
}

dependencies {
    implementation(libs.androidx.core.ktx)
    implementation(libs.androidx.lifecycle.runtime.ktx)
    implementation(libs.androidx.activity.compose)
    implementation(platform(libs.androidx.compose.bom))
    implementation(libs.androidx.core.splashscreen)
    implementation(libs.androidx.compose.ui)
    implementation(libs.androidx.compose.ui.graphics)
    implementation(libs.androidx.compose.ui.tooling.preview)
    implementation(libs.androidx.compose.material3)
    implementation(libs.androidx.compose.material.icons.core)
    implementation(libs.androidx.compose.material.icons.extended)
    implementation(libs.androidx.browser)
    implementation(libs.kotlinx.serialization.json)
    implementation(libs.play.review.ktx)

    // CameraX
    implementation(libs.androidx.camera.core)
    implementation(libs.androidx.camera.camera2)
    implementation(libs.androidx.camera.lifecycle)

    implementation(libs.androidx.camera.view)

    // Navigation Compose (if you want screen routing)
    implementation(libs.androidx.navigation.compose)

    // Photo Picker (already in Activity, but keep updated)
    implementation(libs.androidx.activity.compose)
    implementation(libs.accompanist.navigation.animation)
    implementation(libs.androidx.datastore.preferences)
    implementation(libs.androidx.room.runtime)
    implementation(libs.androidx.room.ktx)

    implementation(platform(libs.firebase.bom))
    implementation(libs.firebase.analytics)
    implementation(libs.hilt.android)
    implementation(libs.androidx.hilt.navigation.compose)
    kapt(libs.hilt.compiler)
    kapt(libs.androidx.room.compiler)


    // Coil for image loading (photo pick screen)
    implementation(libs.coil.compose)
    implementation(libs.androidx.compose.foundation.layout)
    implementation(libs.androidx.appcompat)
    testImplementation(kotlin("test"))
    testImplementation(libs.junit)
    testImplementation("org.robolectric:robolectric:4.13")
    testImplementation(libs.kotlinx.coroutines.test)           // runTest()

    androidTestImplementation(libs.androidx.junit)
    androidTestImplementation(libs.androidx.espresso.core)
    androidTestImplementation(platform(libs.androidx.compose.bom))
    androidTestImplementation(libs.androidx.compose.ui.test.junit4)
    debugImplementation(libs.androidx.compose.ui.tooling)
    debugImplementation(libs.androidx.compose.ui.test.manifest)
}

// Robolectric loads the app classes in its own class loader; without these settings JaCoCo
// records almost nothing for tests that run with Robolectric.
tasks.withType<Test>().configureEach {
    extensions.configure<JacocoTaskExtension> {
        isIncludeNoLocationClasses = true
        excludes = listOf("jdk.internal.*")
    }
}

kapt {
    correctErrorTypes = true
    arguments {
        arg("room.schemaLocation", "$projectDir/schemas")
    }
}
