plugins {
    id("com.android.application") version "9.5.3" apply false
    id("org.jetbrains.kotlin.plugin.compose") version "2.5.0" apply false
    // Mise en forme du Kotlin (ktlint) : ./gradlew ktlintCheck / ktlintFormat (voir docs/qualite.md).
    id("org.jlleitschuh.gradle.ktlint") version "15.0.1" apply false
}
