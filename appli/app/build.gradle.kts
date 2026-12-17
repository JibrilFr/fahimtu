plugins {
    id("com.android.application")
    id("org.jetbrains.kotlin.plugin.compose")
    id("org.jlleitschuh.gradle.ktlint")
}

/**
 * Copie la base de mots produite par le pipeline (`build/fahimtu.sqlite`, à la racine du dépôt)
 * dans les assets de l'appli. Elle n'est pas dans Git : on la construit avec
 * `python pipeline/construire.py`.
 */
abstract class CopierBaseMots : DefaultTask() {
    @get:InputFile
    @get:PathSensitive(PathSensitivity.NONE)
    abstract val base: RegularFileProperty

    @get:OutputDirectory
    abstract val sortie: DirectoryProperty

    @TaskAction
    fun copier() {
        val dossier = sortie.get().asFile
        dossier.deleteRecursively()
        dossier.mkdirs()
        base.get().asFile.copyTo(dossier.resolve("fahimtu.sqlite"), overwrite = true)
    }
}

val copierBaseMots = tasks.register<CopierBaseMots>("copierBaseMots") {
    base.set(rootProject.layout.projectDirectory.file("../build/fahimtu.sqlite"))
    sortie.set(layout.buildDirectory.dir("generated/baseMots"))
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
        versionCode = 5
        versionName = "0.4.1"
        manifestPlaceholders["nomAppli"] = "Fahimtu"
        testInstrumentationRunner = "androidx.test.runner.AndroidJUnitRunner"
    }

    // Clé de signature de publication : fournie par GitHub Actions (variables d'environnement), jamais dans Git.
    val cle = System.getenv("FAHIMTU_KEYSTORE")?.takeIf { it.isNotBlank() }
    signingConfigs {
        if (cle != null) create("publication") {
            storeFile = file(cle)
            storePassword = System.getenv("FAHIMTU_KEYSTORE_PASSWORD")
            keyAlias = System.getenv("FAHIMTU_KEY_ALIAS")
            keyPassword = System.getenv("FAHIMTU_KEY_PASSWORD")
        }
    }

    buildTypes {
        debug {
            // La version installée depuis le PC cohabite avec la version officielle.
            applicationIdSuffix = ".dev"
            versionNameSuffix = "-dev"
            manifestPlaceholders["nomAppli"] = "Fahimtu (dev)"
        }
        release {
            if (cle != null) signingConfig = signingConfigs.getByName("publication")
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

    // Android Lint (./gradlew lintDebug) : les avertissements déjà présents sont mis de côté dans
    // lint-baseline.xml ; seuls les nouveaux problèmes font échouer la vérification (docs/qualite.md).
    lint {
        baseline = file("lint-baseline.xml")
        abortOnError = true
        warningsAsErrors = false
        checkReleaseBuilds = false
        // Les nouvelles versions des bibliothèques sont proposées par Dependabot (.github/dependabot.yml).
        disable += setOf("GradleDependency", "NewerVersionAvailable", "AndroidGradlePluginVersion")
    }
}

// ktlint : règles dans .editorconfig (racine du dépôt). Le code pas encore reformaté est mis de côté
// dans ktlint-baseline.xml (à supprimer une fois tout le code reformaté, voir docs/qualite.md).
ktlint {
    version.set("2.0.0")
    baseline.set(file("ktlint-baseline.xml"))
}

androidComponents {
    onVariants { variant ->
        variant.sources.assets?.addGeneratedSourceDirectory(copierBaseMots, CopierBaseMots::sortie)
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
    implementation("androidx.core:core-ktx:1.17.0")
    implementation("dev.chrisbanes.haze:haze:2.2.0")
    implementation("dev.chrisbanes.haze:haze-blur:2.2.0")
    // Récitation « comme une appli de musique » : lecteur, notification, focus audio (cahier des charges, §16).
    implementation("androidx.media3:media3-exoplayer:1.8.0")
    implementation("androidx.media3:media3-session:1.8.0")
    debugImplementation("androidx.compose.ui:ui-tooling")

    testImplementation("junit:junit:4.13.2")

    // Règles ktlint propres à Jetpack Compose.
    ktlintRuleset("io.nlopez.compose.rules:ktlint:0.7.0")
}

