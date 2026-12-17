package io.github.jibrilfr.fahimtu

import io.github.jibrilfr.fahimtu.donnees.Categorie
import io.github.jibrilfr.fahimtu.donnees.Mot
import io.github.jibrilfr.fahimtu.donnees.Recherche
import io.github.jibrilfr.fahimtu.donnees.Statut
import io.github.jibrilfr.fahimtu.revision.Carte
import io.github.jibrilfr.fahimtu.revision.Comprehension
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
    fun `un mot marque connu recoit une date et la perd quand il ne l'est plus`() {
        val connu = Carte(1, connu = true).avecDateConnu(5_000)
        assertEquals(5_000L, connu.connuLe)
        // Déjà daté : la date ne bouge pas à l'enregistrement suivant.
        assertEquals(5_000L, connu.avecDateConnu(9_000).connuLe)
        assertNull(connu.copy(connu = false).avecDateConnu(9_000).connuLe)
        assertNull(Carte(1).avecDateConnu(9_000).connuLe)
    }

    @Test
    fun `vus recemment, un mot marque connu sans reponse passe devant un mot repondu plus tot`() {
        val maintenant = System.currentTimeMillis()
        val aujourdhui = Jour.du(maintenant)
        val repondu = Carte(1, dernierJour = aujourdhui - 3, vuLe = aujourdhui - 3)
        val connu = Carte(2, connu = true).avecDateConnu(maintenant)
        assertTrue(compareValuesBy(connu.clesVuRecemment(null), repondu.clesVuRecemment(maintenant - 3 * 86_400_000L),
            { it.first }, { it.second }) > 0)
        // Un ancien mot connu, sans date : il reste derrière.
        assertEquals(-1L to -1L, Carte(3, connu = true).clesVuRecemment(null))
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
    fun `la file met les mots gardes d'abord puis la frequence avec les petits mots glisses`() {
        val mots = listOf(mot(1, 50), mot(2, 40), mot(3, 30, lecon = true), mot(4, 20), mot(5, 10, palier = null))
        val cartes = mapOf(
            5 to Carte(5, gardeLe = 2000), 4 to Carte(4, gardeLe = 1000),
            1 to Carte(1).apprise(true, 0),
        )
        val p = Parcours(mots, 150, cartes, 1)
        assertEquals(listOf(4, 5, 2, 3), p.fileNouveaux().map { it.id })
        assertEquals(50.0 / 150, p.vus(), 1e-9)
        assertEquals(3, p.restantsPourObjectif(80))
        assertEquals(listOf(1), p.aReviser().map { it.id })
    }

    @Test
    fun `la premiere seance melange les petits mots colles 2 sur 5 au plus`() {
        // 10 mots courants (1 à 10) et 6 petits mots collés (11 à 16).
        val autres = (1..10).map { mot(it, 1000 - it) }
        val petits = (11..16).map { mot(it, 900 - it, lecon = true) }
        val p = Parcours(autres + petits, 20_000, emptyMap(), 1)
        val file = p.fileNouveaux()
        assertEquals(16, file.size)
        // Le premier mot est un mot courant (il a un son), et le premier groupe a 2 petits mots collés.
        assertTrue(!file[0].leconPetitsMots)
        assertEquals(2, file.take(5).count { it.leconPetitsMots })
        // Jamais plus de 2 petits mots collés sur 5 mots qui se suivent, tant qu'il reste des mots courants.
        file.take(15).windowed(5).forEach { g -> assertTrue("groupe $g", g.count { it.leconPetitsMots } <= 2) }
        // Chaque liste garde son ordre de fréquence.
        assertEquals((1..10).toList(), file.filter { !it.leconPetitsMots }.map { it.id })
        assertEquals((11..16).toList(), file.filter { it.leconPetitsMots }.map { it.id })
    }

    @Test
    fun `tu comprends compte chaque mot selon sa jauge et ses occurrences`() {
        val mots = listOf(mot(1, 600), mot(2, 300), mot(3, 100))
        // Jamais vu : 0.
        assertEquals(0.0, Comprehension.compris(mots, emptyMap()), 1e-9)
        // Tout juste appris : il compte un peu, mais pas en entier.
        val appris = Carte(1).apprise(reussieAuQuiz = true, aujourdhui = 0)
        val c1 = Comprehension.compris(mots, mapOf(1 to appris))
        assertTrue("tout juste appris : $c1", c1 > 0.0 && c1 < 0.6 * 0.2)
        assertEquals(0.6 * appris.maitrise, c1, 1e-6)
        // « Je le connais déjà » : en entier.
        assertEquals(0.6, Comprehension.compris(mots, mapOf(1 to Carte(1, connu = true))), 1e-9)
        // Su (stabilité au-delà de 21 jours) : en entier, comme un mot connu.
        val su = Carte(2, stabilite = 40.0, difficulte = 5.0, vuLe = 0, dernierJour = 0)
        assertEquals(0.3, Comprehension.compris(mots, mapOf(2 to su)), 1e-9)
        // Raté : il retombe presque à zéro.
        var rate = Carte(1).apprise(true, 0)
        rate = rate.revisee(true, 1).revisee(true, rate.revisee(true, 1).echeance!!)
        val avant = Comprehension.compris(mots, mapOf(1 to rate))
        rate = rate.revisee(false, rate.echeance!! + 30)
        val apres = Comprehension.compris(mots, mapOf(1 to rate))
        assertTrue("raté : $avant -> $apres", apres < avant / 2 && apres < 0.6 * 0.15)
        // « Vus » compte en entier tout mot rencontré.
        assertEquals(0.6, Comprehension.vus(mots, mapOf(1 to appris)), 1e-9)
        // Dans un texte, chaque occurrence compte : 1 1 1 3 → 3/4 de mots connus.
        val connus = mapOf(1 to Carte(1, connu = true))
        assertEquals(0.75, Comprehension.comprisDansTexte(intArrayOf(1, 1, 1, 3), connus), 1e-9)
        // Le parcours donne le même chiffre.
        assertEquals(0.6, Parcours(mots, 1000, connus, 1).compris(), 1e-9)
    }

    @Test
    fun `le quiz propose des mauvaises reponses plausibles`() {
        val pronoms = listOf(
            Mot(17, "ـهُ", "ه", null, Categorie.OUTIL, 637, 80, "hou", "hu", "lui, cela", null, null, null, true, null),
            Mot(23, "ـهُمْ", "هم", null, Categorie.OUTIL, 464, 80, "houm", "hum", "eux", null, null, null, true, null),
            Mot(28, "ـكُمْ", "كم", null, Categorie.OUTIL, 395, 80, "koum", "kum", "vous", null, null, null, true, null),
            Mot(40, "ـنا", "نا", null, Categorie.OUTIL, 300, 80, "nâ", "nā", "nous", null, null, null, true, null),
            Mot(45, "ـكَ", "ك", null, Categorie.OUTIL, 290, 80, "ka", "ka", "toi", null, null, null, true, null),
        )
        val autres = listOf(
            Mot(20, "هُوَ", "هو", null, Categorie.OUTIL, 481, 80, "houwa", "huwa", "il, lui", null, null, null, false, null),
            Mot(21, "يَوْم", "يوم", null, Categorie.NOM, 475, 80, "yawm", "yawm", "jour", null, null, null, false, null),
            Mot(24, "أَرْض", "ارض", null, Categorie.NOM, 461, 80, "ard", "arḍ", "terre", null, null, null, false, null),
            Mot(3000, "رَمَضَان", "رمضان", null, Categorie.PROPRE, 1, null, "ramadân", "ramaḍān", "Ramadan", null, null, null, false, null),
        )
        val tous = pronoms + autres
        repeat(20) { graine ->
            val choix = io.github.jibrilfr.fahimtu.revision.ChoixQuiz.choix(pronoms[0], tous, listOf(17, 21, 24), kotlin.random.Random(graine))
            assertEquals(4, choix.size)
            assertTrue(pronoms[0] in choix)
            // « il, lui » serait aussi une bonne réponse pour « lui, cela » : jamais proposé.
            assertTrue(choix.none { it.id == 20 })
            // Un mot rare, d'une autre nature, se devinerait par élimination.
            assertTrue(choix.none { it.id == 3000 })
            // Pour un pronom collé, les mauvaises réponses sont surtout d'autres pronoms collés.
            assertTrue("$choix", choix.count { it.leconPetitsMots } >= 3)
        }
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
