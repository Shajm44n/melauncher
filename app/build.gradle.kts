plugins {
    alias(libs.plugins.android.application)
    alias(libs.plugins.kotlin.compose)
    alias(libs.plugins.kotlin.serialization)
    alias(libs.plugins.roborazzi)
}

android {
    namespace = "io.shah.spaceslauncher"
    compileSdk {
        version = release(37) { minorApiLevel = 2 }
    }

    defaultConfig {
        applicationId = "io.shah.spaceslauncher"
        minSdk = 29
        targetSdk = 37
        // Every build gets its own number (the commit count), shown in Settings › About, so a phone's build is easy to tell.
        val build = runCatching {
            providers.exec { commandLine("git", "rev-list", "--count", "HEAD"); isIgnoreExitValue = true }
                .standardOutput.asText.get().trim().toInt()
        }.getOrDefault(1)
        versionCode = build
        versionName = "0.2.$build"
        // Usage stats go to PostHog only in builds given a project key; without one nothing leaves the phone.
        // Set it in ~/.gradle/gradle.properties (spaces.analytics.key=phc_...) or the SPACES_ANALYTICS_KEY variable.
        val analyticsKey = (providers.gradleProperty("spaces.analytics.key").orNull ?: System.getenv("SPACES_ANALYTICS_KEY") ?: "").trim()
        val analyticsHost = providers.gradleProperty("spaces.analytics.host").orNull ?: "https://eu.i.posthog.com"
        buildConfigField("String", "ANALYTICS_KEY", "\"$analyticsKey\"")
        buildConfigField("String", "ANALYTICS_HOST", "\"$analyticsHost\"")
    }
    buildTypes {
        // For installing the APK straight from a file. Play Protect blocks such installs when an app declares
        // Accessibility or notification-listener services, so this build leaves both out (see src/direct/).
        create("direct") {
            initWith(getByName("debug"))
            // Shrunk like a store build: smaller APK, less to load into memory. Signed with the debug key so it installs from a file.
            isDebuggable = false
            isMinifyEnabled = true
            isShrinkResources = true
            proguardFiles(getDefaultProguardFile("proguard-android-optimize.txt"), "proguard-rules.pro")
            signingConfig = signingConfigs.getByName("debug")
            applicationIdSuffix = ""
            matchingFallbacks += "debug"
            buildConfigField("boolean", "SENSITIVE_SERVICES", "false")
        }
        getByName("debug") { buildConfigField("boolean", "SENSITIVE_SERVICES", "true") }
        getByName("release") {
            buildConfigField("boolean", "SENSITIVE_SERVICES", "true")
            isMinifyEnabled = true
            isShrinkResources = true
            proguardFiles(getDefaultProguardFile("proguard-android-optimize.txt"), "proguard-rules.pro")
        }
    }
    buildFeatures { compose = true; buildConfig = true }
    compileOptions {
        sourceCompatibility = JavaVersion.VERSION_21
        targetCompatibility = JavaVersion.VERSION_21
    }
    testOptions {
        unitTests {
            isIncludeAndroidResources = true
            all {
                it.systemProperty("robolectric.pixelCopyRenderMode", "hardware")
                it.systemProperty("robolectric.dependency.repo.url", "https://maven-central.storage-download.googleapis.com/maven2")
            }
        }
    }
}

kotlin { jvmToolchain(21) }

dependencies {
    implementation(project(":core:model"))
    implementation(project(":engine:switching"))
    implementation(platform(libs.compose.bom))
    implementation(libs.compose.ui)
    implementation(libs.compose.ui.graphics)
    implementation(libs.compose.foundation)
    implementation(libs.compose.material3)
    implementation(libs.compose.icons)
    implementation(libs.activity.compose)
    implementation(libs.lifecycle.viewmodel.compose)
    implementation(libs.lifecycle.runtime.compose)
    implementation(libs.datastore)
    implementation(libs.coroutines.android)
    debugImplementation(libs.compose.ui.tooling)
    debugImplementation(libs.compose.ui.test.manifest)

    testImplementation(libs.junit)
    testImplementation(libs.robolectric)
    testImplementation(libs.androidx.test.core)
    testImplementation(libs.coroutines.test)
    testImplementation(platform(libs.compose.bom))
    testImplementation(libs.compose.ui.test.junit4)
    testImplementation(libs.roborazzi)
    testImplementation(libs.roborazzi.compose)
    testImplementation(libs.roborazzi.junit)
}
