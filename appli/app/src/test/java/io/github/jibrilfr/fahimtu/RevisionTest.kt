package io.github.jibrilfr.fahimtu

import io.github.jibrilfr.fahimtu.donnees.Categorie
import io.github.jibrilfr.fahimtu.donnees.Mot
import io.github.jibrilfr.fahimtu.donnees.Recherche
import io.github.jibrilfr.fahimtu.donnees.Statut
import io.github.jibrilfr.fahimtu.revision.Carte
import io.github.jibrilfr.fahimtu.revision.Fsrs
import io.github.jibrilfr.fahimtu.revision.Jour
import io.github.jibrilfr.fahimtu.revision.Parcours
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test
import java.time.LocalDateTime

class RevisionTest {

    @Test
    fun `l'intervalle vaut la stabilite pour une retention de 90 pour cent`() {
        assertEquals(10, Fsrs.intervalle(10.0))
        assertEquals(1, Fsrs.intervalle(0.3))
        assertEquals(0.9, Fsrs.retrievabilite(10.0, 10.0), 1e-9)
    }

    @Test
    fun `un mot appris revient le lendemain`() {
        val c = Carte(1).apprise(reussieAuQuiz = true, aujourdhui = 100)
        assertEquals(101L, c.echeance)
        assertEquals(Statut.EN_COURS, c.statut)
        assertTrue(c.aReviser(101))
        assertTrue(!c.aReviser(100))
    }

    @Test
    fun `les intervalles s'allongent quand on sait et raccourcissent quand on oublie`() {
        var c = Carte(1).apprise(true, 0)
        var jour = 1L
        val intervalles = mutableListOf<Long>()
        repeat(4) {
            val avant = jour
            c = c.revisee(true, jour)
            jour = c.echeance!!
            intervalles += jour - avant
        }
        assertTrue("intervalles croissants : $intervalles", intervalles.zipWithNext().all { (a, b) -> b > a })
        val avantOubli = c.stabilite!!
        c = c.revisee(false, jour)
        assertTrue(c.stabilite!! < avantOubli)
        assertEquals(jour + 1, c.echeance)
    }

    @Test
    fun `un mot devient su apres plusieurs bonnes reponses espacees`() {
        var c = Carte(1).apprise(true, 0)
        var n = 0
        while (c.statut != Statut.SU && n < 10) { c = c.revisee(true, c.echeance!!); n++ }
        assertEquals(Statut.SU, c.statut)
        assertTrue("trop rapide : $n révisions", n >= 2)
    }

    @Test
    fun `la journee finit a 4 h du matin`() {
        val soir = Jour.aujourdhui(LocalDateTime.of(2026, 12, 16, 23, 30))
        val nuit = Jour.aujourdhui(LocalDateTime.of(2026, 12, 17, 3, 59))
        val matin = Jour.aujourdhui(LocalDateTime.of(2026, 12, 17, 4, 0))
        assertEquals(soir, nuit)
        assertEquals(soir + 1, matin)
    }

    private fun mot(id: Int, occ: Int, palier: Int? = 80, lecon: Boolean = false) = Mot(
        id, "م$id", "م$id", null, Categorie.NOM, occ, palier, "", "", "sens $id", null, null, null, lecon, null,
    )

    @Test
    fun `la file met Ma liste d'abord puis la lecon puis la frequence`() {
        val mots = listOf(mot(1, 50), mot(2, 40), mot(3, 30, lecon = true), mot(4, 20), mot(5, 10, palier = null))
        val cartes = mapOf(
            5 to Carte(5, gardeLe = 2000), 4 to Carte(4, gardeLe = 1000),
            1 to Carte(1).apprise(true, 0),
        )
        val p = Parcours(mots, 150, cartes, 1)
        assertEquals(listOf(4, 5, 3, 2), p.fileNouveaux().map { it.id })
        assertEquals(50.0 / 150, p.couverture(), 1e-9)
        assertEquals(3, p.restantsPourObjectif(80))
        assertEquals(listOf(1), p.aReviser().map { it.id })
    }

    @Test
    fun `serie de jours`() {
        assertEquals(3, Parcours.serie(setOf(8, 9, 10), 10))
        assertEquals(3, Parcours.serie(setOf(8, 9, 10), 11)) // aujourd'hui pas encore fait : la série tient
        assertEquals(0, Parcours.serie(setOf(8, 9), 11))
    }

    @Test
    fun `recherche sans voyelles ni accents`() {
        val m = Mot(10, "كِتاب", "كتاب", null, Categorie.NOM, 200, 80, "kitâb", "kitāb", "livre, écrit", null, null, null, false, null)
        assertNotNull(Recherche.score(m, "كتاب"))
        assertNotNull(Recherche.score(m, "كِتَاب"))
        assertNotNull(Recherche.score(m, "kitab"))
        assertNotNull(Recherche.score(m, "ecrit"))
        assertNull(Recherche.score(m, "maison"))
    }
}
