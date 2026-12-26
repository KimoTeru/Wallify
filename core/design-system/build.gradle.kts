plugins {
    alias(libs.plugins.wallify.kmp.library)
    alias(libs.plugins.wallify.compose)
}

kotlin {
    sourceSets {
        commonMain.dependencies {
            implementation(projects.core.common)
            implementation(projects.core.resources)
            implementation(libs.androidx.lifecycle.runtimeCompose)
            implementation(libs.coil.compose)
            api(libs.androidx.paging.compose)
            api(libs.compose.material3.adaptive)
            api(libs.compose.material3.adaptive.layout)
            api(libs.compose.material3.adaptive.navigation)
            api(libs.compose.material3.adaptive.navigationSuite)
            api(libs.haze)
            implementation(libs.haze.blur)
            implementation(libs.haze.glass)
        }
        commonTest.dependencies {
            implementation(libs.kotlinx.coroutines.test)
        }
        named("androidHostTest").dependencies {
            implementation(libs.androidx.activity.compose)
        }
        // The motion of an icon is seen only in its pixels, and Compose draws them with its native library.
        jvmTest.dependencies {
            implementation(projects.core.testing)
            implementation(compose.desktop.currentOs)
            implementation(libs.compose.uiTest)
        }
    }
}