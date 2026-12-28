plugins {
    alias(libs.plugins.wallify.kmp.library)
    alias(libs.plugins.wallify.api.config)
    alias(libs.plugins.kotlinSerialization)
    alias(libs.plugins.koinCompiler)
}

kotlin {
    sourceSets {
        commonMain.dependencies {
            api(projects.core.common)
            api(projects.core.model)
            implementation(libs.kotlinx.coroutines.core)
            implementation(libs.kotlinx.serialization)
            implementation(libs.koin.core)
            implementation(libs.koin.annotations)
            api(libs.ktor.client.core)
            implementation(libs.ktor.client.content.negotiation)
            implementation(libs.ktor.client.logging)
            implementation(libs.ktor.serialization.kotlinx.json)
        }
        commonTest.dependencies {
            implementation(libs.ktor.client.mock)
            implementation(libs.kotlinx.coroutines.test)
        }
        // Ktor itself logs to SLF4J: without a provider it warns at every start and its own warnings are lost. Only
        // warnings get through (`simplelogger.properties`), the requests go to the log of the app.
        androidMain.dependencies {
            implementation(libs.ktor.client.okhttp)
            runtimeOnly(libs.slf4j.simple)
        }
        jvmMain.dependencies {
            implementation(libs.ktor.client.okhttp)
            runtimeOnly(libs.slf4j.simple)
        }
    }
}