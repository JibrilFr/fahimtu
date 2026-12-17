package io.github.jibrilfr.fahimtu.audio

import android.content.Context
import io.github.jibrilfr.fahimtu.data.StoredEnum
import java.io.File

/**
 * The reciters offered: one MP3 file per verse on EveryAyah (specification, §14).
 * Each one has its word-by-word timing (quran.com, same files): each word lights up when it is pronounced.
 *
 * The constant names are saved in the settings and used in download keys: they must not change.
 * [directory] is also the folder name on the phone (`recitation/<directory>/`).
 */
enum class Reciter(val label: String, val directory: String, val timingKey: String?) : StoredEnum {
    ALAFASY("Mishary Alafasy", "Alafasy_128kbps", "alafasy"),

    // Al-Husary at 64 kb/s: this is the file that exactly matches the timing.
    HUSARY("Mahmoud Khalil Al-Husary", "Husary_64kbps", "husary"),
    MINSHAWI("Mohamed Siddiq Al-Minshawi", "Minshawy_Murattal_128kbps", "minshawi"),
    ABDUL_BASIT("Abdul Basit Abdul Samad", "Abdul_Basit_Murattal_192kbps", "abdul_basit")
    ;

    override val storedName: String get() = name

    fun url(surah: Int, verse: Int) = "https://everyayah.com/data/$directory/%03d%03d.mp3".format(surah, verse)

    /** Downloaded file (recitation pack), if it exists. */
    fun file(context: Context, surah: Int, verse: Int) = File(context.filesDir, "recitation/$directory/%03d%03d.mp3".format(surah, verse))
}
