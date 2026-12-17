package io.github.jibrilfr.fahimtu

import android.app.Application
import android.content.Context
import android.util.Log
import io.github.jibrilfr.fahimtu.audio.AudioPlayer
import io.github.jibrilfr.fahimtu.audio.Downloads
import io.github.jibrilfr.fahimtu.data.AppUpdater
import io.github.jibrilfr.fahimtu.data.ProgressStore
import io.github.jibrilfr.fahimtu.data.SettingsRepository
import io.github.jibrilfr.fahimtu.data.WordDatabase
import kotlin.concurrent.thread
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow

/** Single access point to the data: the word database, the progress and the settings. */
class FahimtuApp : Application() {
    val settings by lazy { SettingsRepository(this) }
    val progress by lazy { ProgressStore(this) }
    val downloads by lazy { Downloads(this) }
    val updater by lazy { AppUpdater(this, settings) }

    private val mutableDatabase = MutableStateFlow<WordDatabase?>(null)

    /** The word database, null until it is ready (copy on first launch: a few seconds). */
    val database: StateFlow<WordDatabase?> = mutableDatabase.asStateFlow()

    private val mutableDatabaseError = MutableStateFlow(false)

    /** True if preparing the words failed (full storage, for example): the app offers to try again. */
    val databaseError: StateFlow<Boolean> = mutableDatabaseError.asStateFlow()

    /** The recitation player, created with the database (it reads the timings from it). */
    @Volatile
    var player: AudioPlayer? = null
        private set

    override fun onCreate() {
        super.onCreate()
        prepareDatabase()
    }

    /** Prepares the word database in the background. If it fails, the app shows it instead of closing. */
    fun prepareDatabase() {
        if (mutableDatabase.value != null) return
        mutableDatabaseError.value = false
        thread(name = "word-database") {
            try {
                val db = WordDatabase(this)
                player = AudioPlayer(this, db)
                mutableDatabase.value = db
            } catch (e: Throwable) {
                Log.e("Fahimtu", "Préparation des mots impossible", e)
                mutableDatabaseError.value = true
            }
        }
    }
}

val Context.app: FahimtuApp get() = applicationContext as FahimtuApp
