plugins {
    alias(libs.plugins.wallify.feature)
}

kotlin {
    sourceSets {
        commonMain.dependencies {
            implementation(projects.feature.splash)
            implementation(projects.feature.auth)
            implementation(projects.feature.feed)
            implementation(projects.feature.photo)
            implementation(projects.feature.downloads)
            implementation(projects.feature.collections)
            implementation(projects.feature.profile)
            implementation(projects.feature.main)
        }
        // The screens of every feature are pressed in the tests of this module: it sees all of them.
        jvmTest.dependencies {
            implementation(libs.compose.uiTest)
            implementation(libs.androidx.navigationEvent.compose)
            implementation(libs.coil.compose)
        }
    }
}