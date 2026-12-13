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

// No dependencies on purpose: the dex is dropped into framework.jar, and any bundled library
// (androidx, ...) would shadow the copy SystemUI and every app ship. Same as ThunderGlassEngine.
