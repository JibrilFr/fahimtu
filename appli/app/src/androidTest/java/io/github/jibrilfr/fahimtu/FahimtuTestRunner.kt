package io.github.jibrilfr.fahimtu

import android.app.Application
import android.content.Context
import androidx.test.runner.AndroidJUnitRunner
import java.io.File

/**
 * The runner of the interface tests. Each test runs in its own process (orchestrator, see `testOptions` in
 * `build.gradle.kts`): before the app starts, the progress and the settings are erased, so every test starts from a
 * first launch, whatever was done before on the phone.
 *
 * Only the test build (« Fahimtu (dev) », `.dev` package) is touched, never the official app. The downloaded sounds and
 * the copy of the word database are kept (big files, slow to get again): the sounds are not played by themselves
 * (`autoPlaySounds` is off by default).
 */
class FahimtuTestRunner : AndroidJUnitRunner() {
    override fun callApplicationOnCreate(app: Application) {
        TestReset.erase(app)
        super.callApplicationOnCreate(app)
    }
}

internal object TestReset {
    /** Preferences kept: the installed sound packs and the version of the word database copy. */
    private val KEPT_PREFERENCES = setOf("packs.xml", "interne.xml")

    fun erase(context: Context) {
        check(context.packageName.endsWith(".dev")) { "The interface tests only run on the test build" }
        File(context.applicationInfo.dataDir, "shared_prefs").listFiles()
            ?.filter { it.name.substringBefore(".bak") !in KEPT_PREFERENCES }
            ?.forEach { it.delete() }
        context.deleteDatabase("progression.db")
    }
}
