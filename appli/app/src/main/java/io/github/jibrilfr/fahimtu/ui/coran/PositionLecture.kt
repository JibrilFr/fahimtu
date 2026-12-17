package io.github.jibrilfr.fahimtu.ui.coran

import android.content.Context
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import io.github.jibrilfr.fahimtu.donnees.Reference

/**
 * La vraie position de lecture du Coran, celle que propose « Reprendre » (liste des sourates) : une seule position,
 * lecture ou écoute, la plus récente l'emporte. En lecture, un verset compte quand il reste affiché quelques
 * secondes (voir `EcranCoran`) ; en écoute, elle suit le verset récité (voir `ecouterCoran`).
 * Ouvrir une sourate par erreur ne l'efface donc pas. Null tant qu'on n'a rien lu.
 *
 * Gardée à part de la position d'affichage (`Contexte.positionCoran`), qui suit la sourate ouverte.
 */
class PositionLecture private constructor(context: Context) {
    private val prefs = context.getSharedPreferences("coran_lecture", Context.MODE_PRIVATE)

    var position by mutableStateOf(lire(context))
        private set

    /** L'astuce « les mots et les numéros se touchent » a été vue (ou un mot a déjà été ouvert). */
    var astuceVue by mutableStateOf(prefs.getBoolean("astuce_vue", false))
        private set

    private fun lire(context: Context): Reference? {
        if (prefs.contains("sourate")) return Reference(prefs.getInt("sourate", 1), prefs.getInt("verset", 0))
        // Première fois : on reprend l'ancienne position si elle montre qu'on avait vraiment lu.
        val ancienne = context.getSharedPreferences("coran", Context.MODE_PRIVATE)
        val s = ancienne.getInt("sourate", 1)
        val v = ancienne.getInt("verset", 0)
        return if (ancienne.contains("sourate") && (v > 0 || s != 1)) Reference(s, v) else null
    }

    fun memoriser(sourate: Int, verset: Int) {
        val p = Reference(sourate, verset)
        if (p == position) return
        position = p
        prefs.edit().putInt("sourate", sourate).putInt("verset", verset).apply()
    }

    fun marquerAstuceVue() {
        if (astuceVue) return
        astuceVue = true
        prefs.edit().putBoolean("astuce_vue", true).apply()
    }

    companion object {
        @Volatile
        private var instance: PositionLecture? = null

        fun de(context: Context): PositionLecture =
            instance ?: synchronized(this) { instance ?: PositionLecture(context.applicationContext).also { instance = it } }
    }
}
