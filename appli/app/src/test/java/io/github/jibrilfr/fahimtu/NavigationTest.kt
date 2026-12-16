package io.github.jibrilfr.fahimtu

import io.github.jibrilfr.fahimtu.donnees.Reference
import io.github.jibrilfr.fahimtu.ui.Ecran
import io.github.jibrilfr.fahimtu.ui.Navigateur
import io.github.jibrilfr.fahimtu.ui.TypeSeance
import io.github.jibrilfr.fahimtu.ui.jeux.TypeJeu
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Test

/** Les écrans ouverts sont retenus en texte quand Android ferme l'appli : on doit retrouver exactement les mêmes. */
class NavigationTest {
    @Test
    fun chaqueEcranSeRetrouveTelQuel() {
        val ecrans = listOf(
            Ecran.Seance(TypeSeance.REVISER),
            Ecran.Fiche(12),
            Ecran.Fiche(34, Reference(2, 255)),
            Ecran.Fiche(56, Reference(1, 3, 2)),
            Ecran.Versets(78),
            Ecran.Jeu(TypeJeu.QUIZ, "tous|p90", 10),
            Ecran.Reglages,
            Ecran.Sourates,
            Ecran.Telechargements,
            Ecran.LeconAlphabet("lettres_1"),
            Ecran.MaProgression,
            Ecran.LeconPetitsMots,
            Ecran.APropos,
        )
        ecrans.forEach { assertEquals(it, Navigateur.decoder(Navigateur.encoder(it))) }
    }

    @Test
    fun uneLigneIncompriseEstIgnoree() {
        assertNull(Navigateur.decoder(""))
        assertNull(Navigateur.decoder("ecran_inconnu"))
        assertNull(Navigateur.decoder("seance\u001FTYPE_INCONNU"))
        assertNull(Navigateur.decoder("fiche"))
    }
}
