package io.github.jibrilfr.fahimtu

import android.app.Application
import android.content.Context
import android.util.Log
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
    val misesAJour by lazy { io.github.jibrilfr.fahimtu.donnees.MisesAJour(this, reglages) }

    private val _base = MutableStateFlow<BaseMots?>(null)

    /** La base de mots, null tant qu'elle n'est pas prête (copie au premier lancement : quelques secondes). */
    val base: StateFlow<BaseMots?> = _base.asStateFlow()

    private val _erreurBase = MutableStateFlow(false)

    /** Vrai si la préparation des mots a échoué (stockage plein, par exemple) : l'appli propose de réessayer. */
    val erreurBase: StateFlow<Boolean> = _erreurBase.asStateFlow()

    /** Le lecteur de récitation, créé avec la base (il en lit le minutage). */
    @Volatile
    var lecteur: io.github.jibrilfr.fahimtu.audio.Lecteur? = null
        private set

    override fun onCreate() {
        super.onCreate()
        preparerBase()
    }

    /** Prépare la base de mots en arrière-plan. En cas d'échec, l'appli l'affiche au lieu de se fermer. */
    fun preparerBase() {
        if (_base.value != null) return
        _erreurBase.value = false
        thread(name = "base-mots") {
            try {
                val b = BaseMots(this)
                lecteur = io.github.jibrilfr.fahimtu.audio.Lecteur(this, b)
                _base.value = b
            } catch (e: Throwable) {
                Log.e("Fahimtu", "Préparation des mots impossible", e)
                _erreurBase.value = true
            }
        }
    }
}

val Context.appli: FahimtuApp get() = applicationContext as FahimtuApp
