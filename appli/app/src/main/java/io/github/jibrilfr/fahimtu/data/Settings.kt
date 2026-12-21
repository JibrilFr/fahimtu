package io.github.jibrilfr.fahimtu.data

import android.content.Context
import android.content.SharedPreferences
import androidx.annotation.StringRes
import androidx.compose.runtime.Composable
import androidx.compose.runtime.ReadOnlyComposable
import androidx.compose.ui.res.stringResource
import androidx.core.content.edit
import io.github.jibrilfr.fahimtu.AppLog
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

/** When the phonetics shows (decision of 19/12/2026). [ALWAYS]: also when the word is to be guessed. */
enum class PhoneticsMode(@StringRes val labelRes: Int) {
    NEVER(R.string.prefs_phonetics_never),
    WITH_ANSWER(R.string.prefs_phonetics_answer),
    ALWAYS(R.string.prefs_phonetics_always)
}

/** All the app settings (specification, §11). */
data class AppSettings(
    val onboardingDone: Boolean = false,
    val alphabetKnown: Boolean = false,
    val alphabetTab: Boolean = true,
    val phonetics: Boolean = true,
    /** The phonetics also shows on the side of the question. Only counts with [phonetics]: see [phoneticsMode]. */
    val phoneticsAlways: Boolean = false,
    val phoneticStyle: PhoneticStyle = PhoneticStyle.FRENCH,
    val goal: Int = 80,
    val pace: Int = 10,
    val pluralsModule: Boolean = false,
    val formsModule: Boolean = false,
    val translation: Translation = Translation.HAMIDULLAH,
    val arabicSize: Float = 1f,
    /** The size of the text in the Quran tab, Arabic and translation. Until it is first stored, it follows [arabicSize]. */
    val quranTextSize: Float = 1f,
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
    /**
     * The pronunciation under each word of the Quran (decision of 21/12/2026). Its own switch, in the Quran tab: until it
     * is first stored, it follows « Toujours » of the phonetics (the people who said they cannot read yet).
     */
    val quranPhonetics: Boolean = false,
    /** Downloads on Wi-Fi only. */
    val wifiOnly: Boolean = true,
    /** At launch, every 4 hours at most, ask GitHub whether a new version exists (decisions of 17 and 19/12/2026). */
    val checkForUpdates: Boolean = true,
    /**
     * Sounds play by themselves when a word appears (new word, card, answer). Off by default (decision of 17/12/2026
     * in the evening): the extracts cut from the recitation are not pleasant to hear without asking.
     */
    val autoPlaySounds: Boolean = false,
    /**
     * How many times in a row « Plus tard » was chosen on the mini-lessons offered before a session (« Ne plus proposer »
     * is a lesson of the progress, see `ATTACHED_WORDS_TIP_DECLINED`).
     */
    val attachedWordsTipPostponements: Int = 0,
    /** Study day of the last « Plus tard » (null: never). */
    val attachedWordsTipPostponedOn: Long? = null,
    /** The games whose rules were already shown (stored names), and « SEANCE » for the session: they only come by themselves once. */
    val gameRulesSeen: Set<String> = emptySet()
) {
    val phoneticsMode: PhoneticsMode
        get() = when {
            !phonetics -> PhoneticsMode.NEVER
            phoneticsAlways -> PhoneticsMode.ALWAYS
            else -> PhoneticsMode.WITH_ANSWER
        }

    fun withPhonetics(mode: PhoneticsMode): AppSettings =
        copy(phonetics = mode != PhoneticsMode.NEVER, phoneticsAlways = mode == PhoneticsMode.ALWAYS)
}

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

    /**
     * Replaces the settings with those of a backup. Only the known settings, with the right type, are kept
     * (see [StoredSettings.fromBackup]): a damaged value falls back to its default instead of breaking the app.
     */
    fun loadJson(o: JSONObject) {
        val values = StoredSettings.fromBackup(o)
        prefs.edit {
            clear()
            values.forEach { (k, v) ->
                when (v) {
                    is Boolean -> putBoolean(k, v)
                    is Int -> putInt(k, v)
                    is Float -> putFloat(k, v)
                    is String -> putString(k, v)
                }
            }
        }
        mutableSettings.value = read()
    }

    private fun read() = StoredSettings.read(prefs.all)

    private fun write(s: AppSettings) = prefs.edit {
        putBoolean("onboarding_fait", s.onboardingDone)
        putBoolean("alphabet_connu", s.alphabetKnown)
        putBoolean("onglet_alphabet", s.alphabetTab)
        putBoolean("phonetique", s.phonetics)
        putBoolean("phonetique_toujours", s.phoneticsAlways)
        putString("style_phonetique", s.phoneticStyle.storedName)
        putInt("objectif", s.goal)
        putInt("rythme", s.pace)
        putBoolean("module_pluriels", s.pluralsModule)
        putBoolean("module_formes", s.formsModule)
        putString("traduction", s.translation.storedName)
        putFloat("taille_arabe", s.arabicSize)
        putFloat("taille_coran", s.quranTextSize)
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
        putBoolean("phonetique_coran", s.quranPhonetics)
        putBoolean("wifi_seulement", s.wifiOnly)
        putBoolean("verifier_mises_a_jour", s.checkForUpdates)
        putBoolean("lecture_auto_sons", s.autoPlaySounds)
        putInt("astuce_petits_mots_reports", s.attachedWordsTipPostponements)
        putInt("astuce_petits_mots_reportee_le", s.attachedWordsTipPostponedOn?.toInt() ?: -1)
        putString("regles_jeux_vues", s.gameRulesSeen.sorted().joinToString(","))
    }
}

/**
 * Reading the stored settings, tolerant: a value of the wrong type (a backup edited by hand, an old bug…) gives the
 * default value, logged, instead of a ClassCastException at each launch. Pure functions: tested without a phone.
 */
internal object StoredSettings {
    private enum class Kind { BOOLEAN, INT, FLOAT, STRING }

    /** The type of each preference key written by [SettingsRepository] (keys of the first version: never change). */
    private val KINDS: Map<String, Kind> = mapOf(
        "onboarding_fait" to Kind.BOOLEAN,
        "alphabet_connu" to Kind.BOOLEAN,
        "onglet_alphabet" to Kind.BOOLEAN,
        "phonetique" to Kind.BOOLEAN,
        "phonetique_toujours" to Kind.BOOLEAN,
        "style_phonetique" to Kind.STRING,
        "objectif" to Kind.INT,
        "rythme" to Kind.INT,
        "module_pluriels" to Kind.BOOLEAN,
        "module_formes" to Kind.BOOLEAN,
        "traduction" to Kind.STRING,
        "taille_arabe" to Kind.FLOAT,
        "taille_coran" to Kind.FLOAT,
        "palette" to Kind.STRING,
        "mode" to Kind.STRING,
        "flou" to Kind.BOOLEAN,
        "noms_onglets" to Kind.BOOLEAN,
        "rappel_actif" to Kind.BOOLEAN,
        "rappel_propose" to Kind.BOOLEAN,
        "rappel_heure_fixe" to Kind.INT,
        "recitateur" to Kind.STRING,
        "surligner_connus" to Kind.BOOLEAN,
        "traductions_visibles" to Kind.BOOLEAN,
        "phonetique_coran" to Kind.BOOLEAN,
        "wifi_seulement" to Kind.BOOLEAN,
        "verifier_mises_a_jour" to Kind.BOOLEAN,
        "lecture_auto_sons" to Kind.BOOLEAN,
        "astuce_petits_mots_reports" to Kind.INT,
        "astuce_petits_mots_reportee_le" to Kind.INT,
        "regles_jeux_vues" to Kind.STRING
    )

    /** The settings from the stored values ([SharedPreferences.getAll]). */
    fun read(values: Map<String, *>): AppSettings {
        fun bool(key: String, default: Boolean) = typed<Boolean>(values, key) ?: default

        fun int(key: String, default: Int) = typed<Int>(values, key) ?: default
        return AppSettings(
            onboardingDone = bool("onboarding_fait", false),
            alphabetKnown = bool("alphabet_connu", false),
            alphabetTab = bool("onglet_alphabet", true),
            phonetics = bool("phonetique", true),
            phoneticsAlways = bool("phonetique_toujours", false),
            phoneticStyle = enum(values, "style_phonetique", PhoneticStyle.FRENCH),
            goal = int("objectif", 80),
            pace = int("rythme", 10),
            pluralsModule = bool("module_pluriels", false),
            formsModule = bool("module_formes", false),
            translation = enum(values, "traduction", Translation.HAMIDULLAH),
            arabicSize = (typed<Number>(values, "taille_arabe"))?.toFloat() ?: 1f,
            quranTextSize = (typed<Number>(values, "taille_coran") ?: typed<Number>(values, "taille_arabe"))?.toFloat() ?: 1f,
            palette = enum(values, "palette", Palette.GOLD),
            themeMode = enum(values, "mode", ThemeMode.AUTO),
            blur = bool("flou", true),
            tabLabels = bool("noms_onglets", true),
            reminderEnabled = bool("rappel_actif", false),
            reminderOffered = bool("rappel_propose", false),
            reminderFixedTime = int("rappel_heure_fixe", -1).takeIf { it >= 0 },
            reciter = enum(values, "recitateur", Reciter.ALAFASY),
            highlightKnown = bool("surligner_connus", true),
            translationsVisible = bool("traductions_visibles", true),
            quranPhonetics = bool("phonetique_coran", bool("phonetique", true) && bool("phonetique_toujours", false)),
            wifiOnly = bool("wifi_seulement", true),
            checkForUpdates = bool("verifier_mises_a_jour", true),
            autoPlaySounds = bool("lecture_auto_sons", false),
            attachedWordsTipPostponements = int("astuce_petits_mots_reports", 0),
            // An Int, not a Long: a backup restored by loadJson writes whole numbers as Int.
            attachedWordsTipPostponedOn = int("astuce_petits_mots_reportee_le", -1).takeIf { it >= 0 }?.toLong(),
            gameRulesSeen = typed<String>(values, "regles_jeux_vues").orEmpty().split(',').filterTo(HashSet()) { it.isNotBlank() }
        )
    }

    /**
     * The values of a backup's settings, ready to store: known keys only, converted to their stored type
     * (JSON writes 1.0 as 1, and whole numbers may come back as Long). Unknown keys and values of the wrong type are
     * dropped and logged: the setting then takes its default value.
     */
    fun fromBackup(o: JSONObject): Map<String, Any> = buildMap {
        o.keys().forEach { key ->
            val kind = KINDS[key]
            val raw = o.opt(key)
            val value: Any? = when (kind) {
                null -> null

                Kind.BOOLEAN -> raw as? Boolean

                Kind.INT -> (raw as? Number)?.takeIf { it.toDouble() % 1.0 == 0.0 }?.toLong()
                    ?.takeIf { it in Int.MIN_VALUE..Int.MAX_VALUE }?.toInt()

                Kind.FLOAT -> (raw as? Number)?.toFloat()?.takeIf { it.isFinite() }

                Kind.STRING -> raw as? String
            }
            if (value == null) {
                AppLog.warn("Backup setting $key ignored: ${if (kind == null) "unknown" else "not a ${kind.name.lowercase()}"}")
            } else {
                put(key, value)
            }
        }
    }

    private inline fun <reified T> typed(values: Map<String, *>, key: String): T? {
        val v = values[key] ?: return null
        if (v is T) return v
        AppLog.warn("Setting $key has the wrong type (${v::class.java.simpleName}): default value used")
        return null
    }

    private inline fun <reified E> enum(values: Map<String, *>, key: String, default: E): E where E : Enum<E>, E : StoredEnum =
        typed<String>(values, key)?.let { n -> enumValues<E>().firstOrNull { it.storedName == n } } ?: default
}
