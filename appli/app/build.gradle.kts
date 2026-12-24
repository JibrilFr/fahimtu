plugins {
    id("com.android.application")
    id("org.jetbrains.kotlin.plugin.compose")
    id("org.jlleitschuh.gradle.ktlint")
}

/**
 * Copies the word database built by the pipeline (`build/fahimtu.sqlite`, at the root of the repository) into the
 * app's assets. It is not in Git: it is built with `python pipeline/build_database.py`.
 */
abstract class CopyWordDatabase : DefaultTask() {
    @get:InputFile
    @get:PathSensitive(PathSensitivity.NONE)
    abstract val database: RegularFileProperty

    @get:OutputDirectory
    abstract val outputDir: DirectoryProperty

    @TaskAction
    fun copy() {
        val dir = outputDir.get().asFile
        dir.deleteRecursively()
        dir.mkdirs()
        database.get().asFile.copyTo(dir.resolve("fahimtu.sqlite"), overwrite = true)
    }
}

val copyWordDatabase = tasks.register<CopyWordDatabase>("copyWordDatabase") {
    database.set(rootProject.layout.projectDirectory.file("../build/fahimtu.sqlite"))
    outputDir.set(layout.buildDirectory.dir("generated/wordDatabase"))
}

android {
    namespace = "io.github.jibrilfr.fahimtu"
    compileSdk {
        version = release(37) { minorApiLevel = 2 }
    }

    defaultConfig {
        applicationId = "io.github.jibrilfr.fahimtu"
        minSdk = 26
        targetSdk = 37
        versionCode = 12
        versionName = "0.8.2"
        manifestPlaceholders["appName"] = "Fahimtu"
        // Interface tests (src/androidTest): a runner that starts each test from a blank progress (docs/qualite.md).
        testInstrumentationRunner = "io.github.jibrilfr.fahimtu.FahimtuTestRunner"
    }

    // Release signing key: provided by GitHub Actions (environment variables), never in Git.
    val keystore = System.getenv("FAHIMTU_KEYSTORE")?.takeIf { it.isNotBlank() }
    signingConfigs {
        if (keystore != null) {
            create("publication") {
                storeFile = file(keystore)
                storePassword = System.getenv("FAHIMTU_KEYSTORE_PASSWORD")
                keyAlias = System.getenv("FAHIMTU_KEY_ALIAS")
                keyPassword = System.getenv("FAHIMTU_KEY_PASSWORD")
            }
        }
    }

    buildTypes {
        debug {
            // The version installed from the computer lives side by side with the official one.
            applicationIdSuffix = ".dev"
            versionNameSuffix = "-dev"
            manifestPlaceholders["appName"] = "Fahimtu (dev)"
        }
        release {
            if (keystore != null) signingConfig = signingConfigs.getByName("publication")
            isMinifyEnabled = true
            isShrinkResources = true
            proguardFiles(getDefaultProguardFile("proguard-android-optimize.txt"), "proguard-rules.pro")
        }
    }

    compileOptions {
        sourceCompatibility = JavaVersion.VERSION_17
        targetCompatibility = JavaVersion.VERSION_17
    }

    buildFeatures {
        compose = true
    }

    // Interface tests: each test runs in its own process (orchestrator), so nothing stays in memory from one test to the
    // next; FahimtuTestRunner erases the progress and the settings before the app starts.
    testOptions {
        execution = "ANDROIDX_TEST_ORCHESTRATOR"
        animationsDisabled = true
    }

    // Android Lint (./gradlew lintDebug): the warnings already present are set aside in lint-baseline.xml;
    // only new problems make the check fail (docs/qualite.md).
    lint {
        baseline = file("lint-baseline.xml")
        abortOnError = true
        warningsAsErrors = false
        checkReleaseBuilds = false
        // New library versions are proposed by Dependabot (.github/dependabot.yml).
        disable += setOf("GradleDependency", "NewerVersionAvailable", "AndroidGradlePluginVersion")
        // Only about local.properties, a file of each computer that is not in Git.
        disable += "PropertyEscape"
        // Displayed texts go in res/values/strings.xml: a text written in an XML layout fails the check.
        // For Compose (not covered by Lint), see HardcodedTextTest.
        error += setOf("HardcodedText")
    }
}

// ktlint: rules in .editorconfig (root of the repository). All the code follows them: no baseline.
ktlint {
    version.set("2.0.0")
}

androidComponents {
    onVariants { variant ->
        variant.sources.assets?.addGeneratedSourceDirectory(copyWordDatabase, CopyWordDatabase::outputDir)
    }
}

dependencies {
    val composeBom = platform("androidx.compose:compose-bom:2026.12.00")
    implementation(composeBom)
    implementation("androidx.compose.material3:material3")
    implementation("androidx.compose.ui:ui")
    implementation("androidx.compose.ui:ui-tooling-preview")
    implementation("androidx.compose.material:material-icons-extended")
    implementation("androidx.activity:activity-compose:1.13.0")
    implementation("androidx.lifecycle:lifecycle-viewmodel-compose:2.11.1")
    implementation("androidx.lifecycle:lifecycle-runtime-compose:2.11.1")
    implementation("androidx.core:core-ktx:1.20.0")
    implementation("dev.chrisbanes.haze:haze:2.3.0")
    implementation("dev.chrisbanes.haze:haze-blur:2.3.0")
    // Recitation "like a music app": player, notification, audio focus (specification, §16).
    implementation("androidx.media3:media3-exoplayer:1.8.0")
    implementation("androidx.media3:media3-session:1.8.0")
    debugImplementation("androidx.compose.ui:ui-tooling")

    testImplementation("junit:junit:4.13.2")
    // The real org.json in unit tests (android.jar only has empty stubs): reading backups, damaged or not.
    testImplementation("org.json:json:20261213")
    // ViewModel tests: a test Main dispatcher and virtual time (same version as the coroutines of the app).
    testImplementation("org.jetbrains.kotlinx:kotlinx-coroutines-test:1.11.0")

    // Interface tests (./gradlew connectedDebugAndroidTest, docs/qualite.md).
    androidTestImplementation(composeBom)
    androidTestImplementation("androidx.compose.ui:ui-test-junit4")
    debugImplementation("androidx.compose.ui:ui-test-manifest")
    androidTestImplementation("androidx.test.ext:junit:1.3.0")
    androidTestImplementation("androidx.test:runner:1.7.0")
    androidTestUtil("androidx.test:orchestrator:1.6.1")

    // ktlint rules specific to Jetpack Compose.
    ktlintRuleset("io.nlopez.compose.rules:ktlint:0.7.0")
}
