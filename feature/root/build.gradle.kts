plugins {
    alias(libs.plugins.wallify.feature)
    alias(libs.plugins.kotlinxBenchmark)
    alias(libs.plugins.roborazzi)
}

kotlin {
    jvm {
        // The screens are measured with the samples of the tests, but apart from them: a benchmark runs for minutes.
        compilations.create("benchmark") {
            associateWith(this@jvm.compilations.getByName("main"))
            associateWith(this@jvm.compilations.getByName("test"))
        }
    }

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
            implementation(libs.roborazzi.desktop)
        }
        named("jvmBenchmark") {
            dependencies {
                implementation(libs.kotlinx.benchmark.runtime)
            }
        }
    }
}

// The accepted look of the screens lies beside the tests, not in git: docs/code/testing.md § Pictures of the screens.
roborazzi {
    outputDir.set(file("src/jvmTest/screenshots"))
}

// How fast the screens are on a desktop: docs/code/performance.md.
benchmark {
    targets {
        register("jvmBenchmark")
    }
    configurations {
        named("main") {
            warmups = 5
            iterations = 5
            iterationTime = 1
            iterationTimeUnit = "s"
            advanced("jvmForks", 1)
        }
    }
}