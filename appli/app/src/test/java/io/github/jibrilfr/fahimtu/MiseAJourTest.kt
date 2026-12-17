package io.github.jibrilfr.fahimtu

import io.github.jibrilfr.fahimtu.donnees.Integrite
import io.github.jibrilfr.fahimtu.donnees.Versions
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test
import java.security.MessageDigest

class MiseAJourTest {
    @Test
    fun nettoyerEnleveLePrefixeEtLeSuffixe() {
        assertEquals("0.3.0", Versions.nettoyer("v0.3.0"))
        assertEquals("0.2.0", Versions.nettoyer("0.2.0-dev"))
        assertEquals("1.0", Versions.nettoyer(" V1.0 "))
    }

    @Test
    fun comparaisonNumeriqueParMorceaux() {
        assertTrue(Versions.plusRecente("v0.10.0", "0.9.0"))
        assertTrue(Versions.plusRecente("v0.3.0", "0.2.0"))
        assertTrue(Versions.plusRecente("1.0.0", "0.99.99"))
        assertTrue(Versions.plusRecente("0.2.1", "0.2.0-dev"))
        assertFalse(Versions.plusRecente("v0.2.0", "0.2.0"))
        assertFalse(Versions.plusRecente("v0.2.0", "0.2.0-dev"))
        assertFalse(Versions.plusRecente("0.1.9", "0.2.0"))
        // Un morceau absent vaut zéro.
        assertEquals(0, Versions.comparer("1.0", "1.0.0"))
        assertTrue(Versions.comparer("1.0.1", "1.0") > 0)
    }

    @Test
    fun empreinteSha256() {
        val sha = Integrite.hexa(MessageDigest.getInstance("SHA-256").digest("abc".toByteArray()))
        assertEquals("ba7816bf8f01cfea414140de5dae2223b00361a396177a9cb410ff61f20015ad", sha)
        assertEquals(sha, Integrite.sha256Attendu("sha256:BA7816BF8F01CFEA414140DE5DAE2223B00361A396177A9CB410FF61F20015AD"))
        assertNull(Integrite.sha256Attendu(null))
        assertNull(Integrite.sha256Attendu("md5:900150983cd24fb0d6963f7d28e17f72"))
        assertNull(Integrite.sha256Attendu("sha256:pasunhexa"))
    }

    @Test
    fun conformiteDuFichier() {
        val sha = "ba7816bf8f01cfea414140de5dae2223b00361a396177a9cb410ff61f20015ad"
        assertTrue(Integrite.conforme(3, sha, 3, "sha256:$sha"))
        // Sans empreinte ni taille annoncées, rien ne bloque.
        assertTrue(Integrite.conforme(3, sha, 0, null))
        // Mauvaise taille ou mauvaise empreinte : refusé.
        assertFalse(Integrite.conforme(2, sha, 3, null))
        assertFalse(Integrite.conforme(3, sha, 3, "sha256:" + "0".repeat(64)))
    }
}
