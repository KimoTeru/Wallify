plugins {
    alias(libs.plugins.wallify.kmp.library)
    alias(libs.plugins.koinCompiler)
}

kotlin {
    // Without it the paths of the `FileProvider` do not get into the app.
    android {
        androidResources.enable = true
    }

    sourceSets {
        commonMain.dependencies {
            implementation(projects.core.common)
            // `WallpaperSetter` speaks in the screens of the model.
            api(projects.core.model)
            // `CacheDirectoryProvider` answers with a `Path`.
            api(libs.okio)
            implementation(libs.kotlinx.coroutines.core)
            implementation(libs.koin.core)
            implementation(libs.koin.annotations)
            implementation(libs.coil.singleton)
        }
        androidMain.dependencies {
            implementation(libs.kotlinx.coroutines.android)
            // `FileProvider`.
            implementation(libs.androidx.core.ktx)
        }
        jvmMain.dependencies {
            implementation(libs.kotlinx.coroutinesSwing)
            // The share menus of macOS and Windows: Java has no way to them.
            implementation(libs.nucleus.share)
        }
    }
}