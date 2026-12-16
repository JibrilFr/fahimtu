package io.github.jibrilfr.fahimtu

import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import io.github.jibrilfr.fahimtu.rappel.Rappel
import io.github.jibrilfr.fahimtu.ui.Appli

class MainActivity : ComponentActivity() {
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        enableEdgeToEdge()
        // L'heure automatique du rappel suit les séances : on la recalcule à chaque ouverture.
        Rappel.programmer(this)
        setContent { Appli(appli) }
    }
}
