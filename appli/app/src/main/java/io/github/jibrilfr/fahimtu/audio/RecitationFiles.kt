package io.github.jibrilfr.fahimtu.audio

/**
 * The recitation files of a reciter: estimated size before downloading, and summary of what is on the phone
 * (« Sons hors ligne »). The files are named SSSVVV.mp3 (surah, verse), as on EveryAyah.
 */
object RecitationFiles {
    /**
     * Size of a verse on EveryAyah ≈ a + b × (number of letters of the verse), in bytes.
     * Measured on 16/12/2026: HEAD requests on 520 verses per reciter (one verse out of 12, across the whole Quran),
     * then linear regression (R² from 0.92 to 0.94). Estimated totals for the 114 surahs:
     * Alafasy 1.71 GB, Husary 1.24 GB, Minshawi 1.67 GB, Abdul Basit 2.68 GB.
     */
    private fun coefficients(r: Reciter): Pair<Double, Double> = when (r.name) {
        "ALAFASY" -> 23_622.0 to 4_756.8

        "HUSARY" -> 3_012.0 to 3_713.8

        "MINSHAWI" -> -1_665.0 to 5_119.8

        "ABDUL_BASIT" -> -1_141.0 to 8_188.2

        // A reciter added later: take the average of the four, until it is measured.
        else -> 6_000.0 to 5_450.0
    }

    /** Number of Arabic letters of each surah (Tanzil text, signs and vowels not counted), from 1 to 114. */
    private val LETTER_COUNTS = intArrayOf(
        139, 25936, 14787, 16106, 12052, 12590, 14265, 5368, 10954, 7540, 7745, 7222, 3519, 3516, 2848, 7742, 6586, 6507, 3888,
        5357, 5000, 5256, 4418, 5683, 3845, 5592, 4766, 5880, 4275, 3453, 2153, 1561, 5696, 3568, 3203, 3039, 3847, 3037, 4806,
        5060, 3355, 3490, 3572, 1474, 2069, 2647, 2408, 2498, 1527, 1507, 1542, 1324, 1441, 1480, 1676, 1738, 2524, 2030, 1950,
        1561, 965, 775, 806, 1091, 1203, 1093, 1349, 1283, 1132, 970, 972, 1115, 869, 1043, 688, 1097, 840, 797, 791, 565, 450,
        348, 763, 459, 482, 271, 315, 399, 594, 357, 269, 333, 185, 121, 176, 304, 131, 416, 175, 183, 177, 142, 90, 153, 115,
        94, 133, 61, 114, 99, 100, 66, 90, 99
    )

    /** Estimated size of a surah for this reciter, in bytes. */
    fun estimatedSize(r: Reciter, surah: Int, verseCount: Int): Long {
        val (a, b) = coefficients(r)
        val letters = LETTER_COUNTS.getOrElse(surah - 1) { 0 }
        return (a * verseCount + b * letters).toLong().coerceAtLeast(verseCount * 20_000L)
    }

    /**
     * The summary of a recitation folder ([files]: name → bytes; [surahs]: number, number of verses).
     * A surah is complete when all its verses (SSSVVV.mp3) are there; otherwise, if it has verses or a
     * part of a verse (`.part`), it is "started", with the space these files take.
     */
    fun summary(files: Map<String, Long>, surahs: List<Pair<Int, Int>>): RecitationOnDevice {
        // What each surah takes, whole files and parts included.
        val used = HashMap<Int, Long>()
        for ((name, size) in files) {
            if (name.length < 10 || !name.substring(0, 6).all { it.isDigit() }) continue
            if (!name.endsWith(".mp3") && !name.endsWith(".mp3.part")) continue
            val s = name.substring(0, 3).toInt()
            used[s] = (used[s] ?: 0L) + size
        }
        val complete = HashMap<Int, Long>()
        val started = HashMap<Int, Long>()
        for ((s, n) in surahs) {
            var total = 0L
            var isComplete = true
            for (v in 1..n) {
                val t = files["%03d%03d.mp3".format(s, v)]
                if (t == null || t <= 0L) {
                    isComplete = false
                    break
                }
                total += t
            }
            if (isComplete) {
                complete[s] = total
            } else {
                used[s]?.takeIf { it > 0 }?.let { started[s] = it }
            }
        }
        return RecitationOnDevice(complete, started)
    }
}
