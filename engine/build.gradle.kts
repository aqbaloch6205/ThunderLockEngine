plugins {
    alias(libs.plugins.android.library)
}

android {
    namespace = "com.thunder.lock"
    compileSdk {
        version = release(37)
    }

    defaultConfig {
        minSdk = 36
    }

    compileOptions {
        sourceCompatibility = JavaVersion.VERSION_17
        targetCompatibility = JavaVersion.VERSION_17
    }
    lint {
        abortOnError = false
    }
}

dependencies {
    implementation(libs.androidx.core.ktx)
    implementation(libs.lyricon.subscriber)
    implementation(libs.superlyric.api)
}
