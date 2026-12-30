plugins {
    alias(libs.plugins.android.library)
    alias(libs.plugins.kotlin.android)
}

android {
    namespace = "org.nexustv.remote"
    compileSdk = 36
    defaultConfig { minSdk = 26 }
    compileOptions {
        sourceCompatibility = JavaVersion.VERSION_17
        targetCompatibility = JavaVersion.VERSION_17
    }
}

kotlin { jvmToolchain(17) }

dependencies {
    api(project(":shared:networking"))
    api(libs.lifecycle.viewmodel)
    implementation(libs.dadb)
    implementation(libs.datastore)
    implementation(libs.coroutines.android)
}
