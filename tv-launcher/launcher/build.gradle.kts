plugins {
    alias(libs.plugins.android.library)
    alias(libs.plugins.kotlin.android)
    alias(libs.plugins.compose.compiler)
}

android {
    namespace = "org.nexustv.launcher.home"
    compileSdk = 36
    defaultConfig { minSdk = 23 }
    buildFeatures { compose = true }
    compileOptions {
        sourceCompatibility = JavaVersion.VERSION_17
        targetCompatibility = JavaVersion.VERSION_17
    }
}

kotlin { jvmToolchain(17) }

dependencies {
    api(project(":tv-launcher:apps"))
    api(project(":tv-launcher:settings"))
    implementation(project(":tv-launcher:ui"))
    api(libs.lifecycle.viewmodel)
    implementation(libs.compose.runtime.saveable)
    implementation(libs.coroutines.android)
}
