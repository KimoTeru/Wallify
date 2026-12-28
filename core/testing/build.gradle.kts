plugins {
    alias(libs.plugins.wallify.kmp.library)
}

// Only for tests: modules take it in `commonTest`, never in `commonMain`, so nothing of it gets into the apps.
kotlin {
    sourceSets {
        commonMain.dependencies {
            api(projects.core.common)
            api(projects.core.model)
            api(projects.core.domain)
            api(projects.core.platform)
            api(projects.core.presentation)
        }
        commonTest.dependencies {
            implementation(libs.kotlinx.coroutines.test)
        }
    }
}