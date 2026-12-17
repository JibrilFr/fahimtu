package io.github.jibrilfr.fahimtu

import android.content.res.Configuration
import android.graphics.drawable.ColorDrawable
import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import io.github.jibrilfr.fahimtu.donnees.Mode
import io.github.jibrilfr.fahimtu.rappel.Rappel
import io.github.jibrilfr.fahimtu.ui.Appli
import io.github.jibrilfr.fahimtu.ui.theme.appliquerModeFenetre
import io.github.jibrilfr.fahimtu.ui.theme.barresSysteme

class MainActivity : ComponentActivity() {
    override fun onCreate(savedInstanceState: Bundle?) {
        // Le mode clair ou sombre de l'appli, appliqué avant le premier dessin : pas d'éclair clair au démarrage,
        // et les icônes de la barre d'état (heure, batterie) lisibles dès la première image.
        val mode = appli.reglages.valeur.mode
        appliquerModeFenetre(this, mode)
        super.onCreate(savedInstanceState)
        val sombre = when (mode) {
            Mode.CLAIR -> false
            Mode.SOMBRE -> true
            Mode.AUTO -> (resources.configuration.uiMode and Configuration.UI_MODE_NIGHT_MASK) == Configuration.UI_MODE_NIGHT_YES
        }
        // Avant Android 12, le mode de la fenêtre suit le téléphone : on corrige au moins le fond tout de suite.
        window.setBackgroundDrawable(ColorDrawable(if (sombre) 0xFF0F1117.toInt() else 0xFFEDE4D2.toInt()))
        barresSysteme(sombre)
        // L'heure automatique du rappel suit les séances : on la recalcule à chaque ouverture.
        Rappel.programmer(this)
        // Une nouvelle version sur GitHub ? Au plus une fois par jour, en arrière-plan, sans rien afficher en cas d'échec.
        if (savedInstanceState == null) appli.misesAJour.verifierSiBesoin()
        setContent { Appli(appli) }
    }

    /**
     * L'appli passe en arrière-plan : le son d'un mot ou d'une lettre s'arrête tout de suite (ce n'est pas un média).
     * Seule la récitation continue, avec sa notification. Une rotation de l'écran ne coupe rien.
     */
    override fun onStop() {
        super.onStop()
        if (!isChangingConfigurations) appli.lecteur?.arreterSonsCourts()
    }
}
