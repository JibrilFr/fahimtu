package io.github.jibrilfr.fahimtu

import android.app.Application
import android.content.Context
import io.github.jibrilfr.fahimtu.donnees.BaseMots
import io.github.jibrilfr.fahimtu.donnees.DepotReglages
import io.github.jibrilfr.fahimtu.donnees.Progression
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlin.concurrent.thread

/** Point d'accès unique aux données : la base de mots, la progression et les réglages. */
class FahimtuApp : Application() {
    val reglages by lazy { DepotReglages(this) }
    val progression by lazy { Progression(this) }
    val telechargements by lazy { io.github.jibrilfr.fahimtu.audio.Telechargements(this) }

    private val _base = MutableStateFlow<BaseMots?>(null)

    /** La base de mots, null tant qu'elle n'est pas prête (copie au premier lancement : quelques secondes). */
    val base: StateFlow<BaseMots?> = _base.asStateFlow()

    /** Le lecteur de récitation, créé avec la base (il en lit le minutage). */
    @Volatile
    var lecteur: io.github.jibrilfr.fahimtu.audio.Lecteur? = null
        private set

    override fun onCreate() {
        super.onCreate()
        thread(name = "base-mots") {
            val b = BaseMots(this)
            lecteur = io.github.jibrilfr.fahimtu.audio.Lecteur(this, b)
            _base.value = b
        }
    }
}

val Context.appli: FahimtuApp get() = applicationContext as FahimtuApp
