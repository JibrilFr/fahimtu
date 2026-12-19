package io.github.jibrilfr.fahimtu

import io.github.jibrilfr.fahimtu.data.Integrity
import io.github.jibrilfr.fahimtu.data.UpdateSchedule
import io.github.jibrilfr.fahimtu.data.Versions
import java.security.MessageDigest
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test

class AppUpdaterTest {
    @Test
    fun cleanRemovesPrefixAndSuffix() {
        assertEquals("0.3.0", Versions.clean("v0.3.0"))
        assertEquals("0.2.0", Versions.clean("0.2.0-dev"))
        assertEquals("1.0", Versions.clean(" V1.0 "))
    }

    @Test
    fun numericComparisonPartByPart() {
        assertTrue(Versions.isNewer("v0.10.0", "0.9.0"))
        assertTrue(Versions.isNewer("v0.3.0", "0.2.0"))
        assertTrue(Versions.isNewer("1.0.0", "0.99.99"))
        assertTrue(Versions.isNewer("0.2.1", "0.2.0-dev"))
        assertFalse(Versions.isNewer("v0.2.0", "0.2.0"))
        assertFalse(Versions.isNewer("v0.2.0", "0.2.0-dev"))
        assertFalse(Versions.isNewer("0.1.9", "0.2.0"))
        // A missing part counts as zero.
        assertEquals(0, Versions.compare("1.0", "1.0.0"))
        assertTrue(Versions.compare("1.0.1", "1.0") > 0)
    }

    @Test
    fun sha256Digest() {
        val sha = Integrity.hex(MessageDigest.getInstance("SHA-256").digest("abc".toByteArray()))
        assertEquals("ba7816bf8f01cfea414140de5dae2223b00361a396177a9cb410ff61f20015ad", sha)
        assertEquals(sha, Integrity.expectedSha256("sha256:BA7816BF8F01CFEA414140DE5DAE2223B00361A396177A9CB410FF61F20015AD"))
        assertNull(Integrity.expectedSha256(null))
        assertNull(Integrity.expectedSha256("md5:900150983cd24fb0d6963f7d28e17f72"))
        assertNull(Integrity.expectedSha256("sha256:pasunhexa"))
    }

    @Test
    fun fileMatchesAnnouncement() {
        val sha = "ba7816bf8f01cfea414140de5dae2223b00361a396177a9cb410ff61f20015ad"
        assertTrue(Integrity.matches(3, sha, 3, "sha256:$sha"))
        // Without announced digest or size, nothing blocks.
        assertTrue(Integrity.matches(3, sha, 0, null))
        // Wrong size or wrong digest: refused.
        assertFalse(Integrity.matches(2, sha, 3, null))
        assertFalse(Integrity.matches(3, sha, 3, "sha256:" + "0".repeat(64)))
    }

    @Test
    fun `a check is due every four hours`() {
        val hour = 60 * 60 * 1000L
        val last = 1_000 * hour
        assertFalse(UpdateSchedule.isCheckDue(last, last + 3 * hour))
        assertTrue(UpdateSchedule.isCheckDue(last, last + 4 * hour))
        // Never checked, or the clock of the phone went back: check.
        assertTrue(UpdateSchedule.isCheckDue(0, last))
        assertTrue(UpdateSchedule.isCheckDue(last, last - hour))
    }
}
