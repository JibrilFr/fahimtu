package io.github.jibrilfr.fahimtu.ui

import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.size
import androidx.compose.material3.Icon
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.SolidColor
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.StrokeJoin
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.graphics.vector.PathParser
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import io.github.jibrilfr.fahimtu.ui.theme.PoliceArabe

/**
 * Les icônes de la barre du bas, dessinées comme dans la maquette (traits arrondis de 1,9) :
 * maison, manette, bulle de parole avec « ع » (un mot), livre ouvert avec sa reliure (le Coran), la lettre « ب ».
 */
private fun icone(nom: String, traits: List<String>, pleins: List<String> = emptyList()): ImageVector {
    val b = ImageVector.Builder(nom, 24.dp, 24.dp, 24f, 24f)
    traits.forEach { d ->
        b.addPath(
            PathParser().parsePathString(d).toNodes(), stroke = SolidColor(Color.Black), strokeLineWidth = 1.9f,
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

private val Bulle = icone("bulle", listOf("M6 4h12a3 3 0 0 1 3 3v8a3 3 0 0 1-3 3h-6l-4.5 3.5V18H6a3 3 0 0 1-3-3V7a3 3 0 0 1 3-3z"))

private val Livre = icone(
    "livre",
    listOf("M12 6.5C10 5 7 4.6 3.5 5v13c3.5-.4 6.5 0 8.5 1.5 2-1.5 5-1.9 8.5-1.5V5C17 4.6 14 5 12 6.5z", "M12 6.5v13"),
)

@Composable
fun IconeOnglet(onglet: Onglet, teinte: Color, taille: Dp = 24.dp) {
    when (onglet) {
        Onglet.ACCUEIL -> Icon(Maison, null, Modifier.size(taille), tint = teinte)
        Onglet.JEUX -> Icon(Manette, null, Modifier.size(taille), tint = teinte)
        Onglet.CORAN -> Icon(Livre, null, Modifier.size(taille), tint = teinte)
        Onglet.MOTS -> Box(Modifier.size(taille), contentAlignment = Alignment.Center) {
            Icon(Bulle, null, Modifier.size(taille), tint = teinte)
            Text("ع", style = TextStyle(fontFamily = PoliceArabe, fontSize = 11.sp, lineHeight = 11.sp, color = teinte),
                modifier = Modifier.align(Alignment.Center))
        }
        Onglet.ALPHABET -> Box(Modifier.size(taille), contentAlignment = Alignment.Center) {
            Text("ب", style = TextStyle(fontFamily = PoliceArabe, fontSize = 22.sp, lineHeight = 22.sp, color = teinte))
        }
    }
}
