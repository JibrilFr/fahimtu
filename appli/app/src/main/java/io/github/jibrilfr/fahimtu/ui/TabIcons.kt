package io.github.jibrilfr.fahimtu.ui

import androidx.compose.foundation.layout.size
import androidx.compose.material3.Icon
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.SolidColor
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.StrokeJoin
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.graphics.vector.PathParser
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp

/**
 * Les icônes de la barre du bas, dessinées comme dans la maquette (traits arrondis de 1,9) :
 * maison, manette, bulle de parole avec « ع » (un mot), livre ouvert avec sa reliure (le Coran), la lettre « ب ».
 *
 * Les lettres arabes sont de vrais tracés, pas du texte : elles gardent leur place et leur taille quelle que soit
 * la police du téléphone (avec du texte, le « ب » ne s'affichait pas et le « ع » glissait hors de la bulle).
 */
private fun icone(nom: String, traits: List<String>, pleins: List<String> = emptyList(), epaisseur: Map<Int, Float> = emptyMap()): ImageVector {
    val b = ImageVector.Builder(nom, 24.dp, 24.dp, 24f, 24f)
    traits.forEachIndexed { i, d ->
        b.addPath(
            PathParser().parsePathString(d).toNodes(), stroke = SolidColor(Color.Black), strokeLineWidth = epaisseur[i] ?: 1.9f,
            strokeLineCap = StrokeCap.Round, strokeLineJoin = StrokeJoin.Round,
        )
    }
    pleins.forEach { d -> b.addPath(PathParser().parsePathString(d).toNodes(), fill = SolidColor(Color.Black)) }
    return b.build()
}

private val Maison = icone("maison", listOf("M4 10.5 12 4l8 6.5V19a1.5 1.5 0 0 1-1.5 1.5H15v-6H9v6H5.5A1.5 1.5 0 0 1 4 19z"))

private val Manette = icone(
    "manette",
    listOf("M8 7h8a5.5 5.5 0 0 1 5.5 5.5a5.5 5.5 0 0 1-5.5 5.5H8a5.5 5.5 0 0 1-5.5-5.5A5.5 5.5 0 0 1 8 7z", "M7.5 10.5v4M5.5 12.5h4"),
    listOf("M14.5 11.3a1 1 0 1 0 2 0a1 1 0 1 0-2 0z", "M16.6 13.9a1 1 0 1 0 2 0a1 1 0 1 0-2 0z"),
)

/**
 * Bulle de parole avec la lettre « ع » dedans : la tête de la lettre (petit arc ouvert vers la droite),
 * puis sa grande queue qui repart vers la gauche et revient à droite. Trait un peu plus fin pour la lettre,
 * pour qu'elle respire dans la bulle.
 */
private val BulleAin = icone(
    "bulle_ain",
    listOf(
        "M6 4h12a3 3 0 0 1 3 3v8a3 3 0 0 1-3 3h-6l-4.5 3.5V18H6a3 3 0 0 1-3-3V7a3 3 0 0 1 3-3z",
        "M14.5 8.0C13.8 6.9 11.7 6.9 11.2 8.1C10.8 9.2 11.8 10.0 13.9 10.0C11.4 10.1 9.5 11.4 9.5 13.2C9.5 15.1 11.6 15.9 15.0 15.4",
    ),
    epaisseur = mapOf(1 to 1.7f),
)

private val Livre = icone(
    "livre",
    listOf("M12 6.5C10 5 7 4.6 3.5 5v13c3.5-.4 6.5 0 8.5 1.5 2-1.5 5-1.9 8.5-1.5V5C17 4.6 14 5 12 6.5z", "M12 6.5v13"),
)

/**
 * La lettre « ب » seule : la petite dent à droite, le corps plat qui court vers la gauche et remonte au bout,
 * et le point en dessous.
 */
private val LettreBa = icone(
    "lettre_ba",
    listOf("M19.8 6.2C20.4 9.3 19.3 12 16.5 12H6.8C4.7 12 3.6 10.5 3.9 8.1"),
    listOf("M10.6 16.4a1.6 1.6 0 1 0 3.2 0a1.6 1.6 0 1 0-3.2 0z"),
)

/** L'image vectorielle de chaque onglet. */
fun Onglet.dessin(): ImageVector = when (this) {
    Onglet.ACCUEIL -> Maison
    Onglet.JEUX -> Manette
    Onglet.MOTS -> BulleAin
    Onglet.CORAN -> Livre
    Onglet.ALPHABET -> LettreBa
}

@Composable
fun IconeOnglet(onglet: Onglet, teinte: Color, taille: Dp = 24.dp, modifier: Modifier = Modifier) {
    Icon(onglet.dessin(), null, modifier.size(taille), tint = teinte)
}
