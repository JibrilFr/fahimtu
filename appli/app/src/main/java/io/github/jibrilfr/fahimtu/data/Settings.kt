package io.github.jibrilfr.fahimtu.data

import android.content.Context
import android.content.SharedPreferences
import androidx.annotation.StringRes
import androidx.compose.runtime.Composable
import androidx.compose.runtime.ReadOnlyComposable
import androidx.compose.ui.res.stringResource
import androidx.core.content.edit
import io.github.jibrilfr.fahimtu.R
import io.github.jibrilfr.fahimtu.audio.Reciter
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import org.json.JSONObject

/**
 * An enum saved in the preferences (and in the progress export) under [storedName].
 * The stored names come from the first, French version of the code: they must never change,
 * otherwise users lose their settings. The order of the constants must not change either (choice lists use it).
 */
interface StoredEnum {
    val storedName: String
}

enum class Palette(@StringRes val labelRes: Int, override val storedName: String) : StoredEnum {
    GOLD(R.string.prefs_palette_gold, "OR"),
    EMERALD(R.string.prefs_palette_emerald, "EMERAUDE"),
    SYSTEM(R.string.prefs_palette_system, "TELEPHONE");

    val label: String
        @Composable @ReadOnlyComposable
        get() = stringResource(labelRes)
}

enum class ThemeMode(@StringRes val labelRes: Int, override val storedName: String) : StoredEnum {
    AUTO(R.string.prefs_theme_auto, "AUTO"),
    LIGHT(R.string.prefs_theme_light, "CLAIR"),
    DARK(R.string.prefs_theme_dark, "SOMBRE");

    val label: String
        @Composable @ReadOnlyComposable
        get() = stringResource(labelRes)
}

enum class PhoneticStyle(@StringRes val labelRes: Int, override val storedName: String) : StoredEnum {
    FRENCH(R.string.prefs_phonetic_french, "FRANCAISE"),
    ACADEMIC(R.string.prefs_phonetic_academic, "ACADEMIQUE");

    val label: String
        @Composable @ReadOnlyComposable
        get() = stringResource(labelRes)
}

/**
 * The French translations of the database, under the name of their source ([source]: a value of the database, never
 * translated). [labelRes]: the displayed name.
 */
enum class Translation(val source: String, @StringRes val labelRes: Int) : StoredEnum {
    HAMIDULLAH("Hamidullah", R.string.prefs_translation_hamidullah),
    MAACH("Rachid Maach", R.string.prefs_translation_maach),
    MONTADA("Montada (Noor International)", R.string.prefs_translation_montada),
    MUKHTASAR("Al-Mukhtasar (explication)", R.string.prefs_translation_mukhtasar)
    ;

    override val storedName: String get() = name

    val label: String
        @Composable @ReadOnlyComposable
        get() = stringResource(labelRes)
}

/** All the app settings (specification, §11). */
data class AppSettings(
    val onboardingDone: Boolean = false,
    val alphabetKnown: Boolean = false,
    val alphabetTab: Boolean = true,
    val phonetics: Boolean = true,
    val phoneticStyle: PhoneticStyle = PhoneticStyle.FRENCH,
    val goal: Int = 80,
    val pace: Int = 10,
    val pluralsModule: Boolean = false,
    val formsModule: Boolean = false,
    val translation: Translation = Translation.HAMIDULLAH,
    val arabicSize: Float = 1f,
    val palette: Palette = Palette.GOLD,
    val themeMode: ThemeMode = ThemeMode.AUTO,
    val blur: Boolean = true,
    /** The name of each tab under its icon, in the bottom bar (decided on 16/12/2026). */
    val tabLabels: Boolean = true,
    val reminderEnabled: Boolean = false,
    /** The reminder has already been offered (at the end of the first session). */
    val reminderOffered: Boolean = false,
    /** Fixed reminder time in minutes after midnight; null = automatic time. */
    val reminderFixedTime: Int? = null,
    val reciter: Reciter = Reciter.ALAFASY,
    val highlightKnown: Boolean = true,
    val translationsVisible: Boolean = true,
    /** Downloads on Wi-Fi only. */
    val wifiOnly: Boolean = true,
    /** Once a day, ask GitHub whether a new version exists (decision of 17/12/2026). */
    val checkForUpdates: Boolean = true,
    /**
     * Sounds play by themselves when a word appears (new word, card, answer). Off by default (decision of 17/12/2026
     * in the evening): the extracts cut from the recitation are not pleasant to hear without asking.
     */
    val autoPlaySounds: Boolean = false,
    /**
     * How many times « Plus tard » was chosen on the tip « Les petits mots collés » offered before a session (« Jamais »
     * is a lesson of the progress, see `ATTACHED_WORDS_TIP_DECLINED`).
     */
    val attachedWordsTipPostponements: Int = 0,
    /** Study day of the last « Plus tard » (null: never). */
    val attachedWordsTipPostponedOn: Long? = null
)

/**
 * The settings, stored in the "reglages" preferences. The preference keys (and the enum values, see [StoredEnum])
 * are those of the first version: they must never change.
 */
class SettingsRepository(context: Context) {
    private val prefs: SharedPreferences = context.getSharedPreferences("reglages", Context.MODE_PRIVATE)

    private val mutableSettings = MutableStateFlow(read())
    val settings: StateFlow<AppSettings> = mutableSettings.asStateFlow()

    val current: AppSettings get() = mutableSettings.value

    fun update(f: (AppSettings) -> AppSettings) {
        val s = f(mutableSettings.value)
        write(s)
        mutableSettings.value = s
    }

    fun toJson(): JSONObject = JSONObject().apply { prefs.all.forEach { (k, v) -> put(k, v) } }

    fun loadJson(o: JSONObject) {
        prefs.edit {
            clear()
            o.keys().forEach { k ->
                when (val v = o.get(k)) {
                    // JSON writes 1.0 as 1: the Arabic size must stay a float.
                    is Number if k == "taille_arabe" -> putFloat(k, v.toFloat())

                    is Boolean -> putBoolean(k, v)

                    is Int -> putInt(k, v)

                    is Long -> putInt(k, v.toInt())

                    is Double -> putFloat(k, v.toFloat())

                    is String -> putString(k, v)
                }
            }
        }
        mutableSettings.value = read()
    }

    private fun read() = AppSettings(
        onboardingDone = prefs.getBoolean("onboarding_fait", false),
        alphabetKnown = prefs.getBoolean("alphabet_connu", false),
        alphabetTab = prefs.getBoolean("onglet_alphabet", true),
        phonetics = prefs.getBoolean("phonetique", true),
        phoneticStyle = readEnum("style_phonetique", PhoneticStyle.FRENCH),
        goal = prefs.getInt("objectif", 80),
        pace = prefs.getInt("rythme", 10),
        pluralsModule = prefs.getBoolean("module_pluriels", false),
        formsModule = prefs.getBoolean("module_formes", false),
        translation = readEnum("traduction", Translation.HAMIDULLAH),
        arabicSize = (prefs.all["taille_arabe"] as? Number)?.toFloat() ?: 1f,
        palette = readEnum("palette", Palette.GOLD),
        themeMode = readEnum("mode", ThemeMode.AUTO),
        blur = prefs.getBoolean("flou", true),
        tabLabels = prefs.getBoolean("noms_onglets", true),
        reminderEnabled = prefs.getBoolean("rappel_actif", false),
        reminderOffered = prefs.getBoolean("rappel_propose", false),
        reminderFixedTime = prefs.getInt("rappel_heure_fixe", -1).takeIf { it >= 0 },
        reciter = readEnum("recitateur", Reciter.ALAFASY),
        highlightKnown = prefs.getBoolean("surligner_connus", true),
        translationsVisible = prefs.getBoolean("traductions_visibles", true),
        wifiOnly = prefs.getBoolean("wifi_seulement", true),
        checkForUpdates = prefs.getBoolean("verifier_mises_a_jour", true),
        autoPlaySounds = prefs.getBoolean("lecture_auto_sons", false),
        attachedWordsTipPostponements = prefs.getInt("astuce_petits_mots_reports", 0),
        // An Int, not a Long: a backup restored by loadJson writes whole numbers as Int.
        attachedWordsTipPostponedOn = prefs.getInt("astuce_petits_mots_reportee_le", -1).takeIf { it >= 0 }?.toLong()
    )

    private fun write(s: AppSettings) = prefs.edit {
        putBoolean("onboarding_fait", s.onboardingDone)
        putBoolean("alphabet_connu", s.alphabetKnown)
        putBoolean("onglet_alphabet", s.alphabetTab)
        putBoolean("phonetique", s.phonetics)
        putString("style_phonetique", s.phoneticStyle.storedName)
        putInt("objectif", s.goal)
        putInt("rythme", s.pace)
        putBoolean("module_pluriels", s.pluralsModule)
        putBoolean("module_formes", s.formsModule)
        putString("traduction", s.translation.storedName)
        putFloat("taille_arabe", s.arabicSize)
        putString("palette", s.palette.storedName)
        putString("mode", s.themeMode.storedName)
        putBoolean("flou", s.blur)
        putBoolean("noms_onglets", s.tabLabels)
        putBoolean("rappel_actif", s.reminderEnabled)
        putBoolean("rappel_propose", s.reminderOffered)
        putInt("rappel_heure_fixe", s.reminderFixedTime ?: -1)
        putString("recitateur", s.reciter.storedName)
        putBoolean("surligner_connus", s.highlightKnown)
        putBoolean("traductions_visibles", s.translationsVisible)
        putBoolean("wifi_seulement", s.wifiOnly)
        putBoolean("verifier_mises_a_jour", s.checkForUpdates)
        putBoolean("lecture_auto_sons", s.autoPlaySounds)
        putInt("astuce_petits_mots_reports", s.attachedWordsTipPostponements)
        putInt("astuce_petits_mots_reportee_le", s.attachedWordsTipPostponedOn?.toInt() ?: -1)
    }

    private inline fun <reified E> readEnum(key: String, default: E): E where E : Enum<E>, E : StoredEnum =
        prefs.getString(key, null)?.let { n -> enumValues<E>().firstOrNull { it.storedName == n } } ?: default
}
