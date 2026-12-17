package io.github.jibrilfr.fahimtu.donnees

import android.content.Context
import android.content.SharedPreferences
import androidx.core.content.edit
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import org.json.JSONObject

enum class Palette(val libelle: String) { OR("Or"), EMERAUDE("Émeraude"), TELEPHONE("Couleurs du téléphone") }

enum class Mode(val libelle: String) { AUTO("Automatique"), CLAIR("Clair"), SOMBRE("Sombre") }

enum class StylePhonetique(val libelle: String) { FRANCAISE("Française"), ACADEMIQUE("Académique") }

/** Les traductions françaises de la base, sous le nom de leur source. */
enum class Traduction(val source: String, val libelle: String) {
    HAMIDULLAH("Hamidullah", "Muhammad Hamidullah"),
    MAACH("Rachid Maach", "Rachid Maach"),
    MONTADA("Montada (Noor International)", "Montada"),
    MUKHTASAR("Al-Mukhtasar (explication)", "Al-Mukhtasar (explication courte)"),
}

/** Tous les réglages de l'appli (cahier des charges, §11). */
data class Reglages(
    val onboardingFait: Boolean = false,
    val alphabetConnu: Boolean = false,
    val ongletAlphabet: Boolean = true,
    val phonetique: Boolean = true,
    val stylePhonetique: StylePhonetique = StylePhonetique.FRANCAISE,
    val objectif: Int = 80,
    val rythme: Int = 10,
    val modulePluriels: Boolean = false,
    val moduleFormes: Boolean = false,
    val traduction: Traduction = Traduction.HAMIDULLAH,
    val tailleArabe: Float = 1f,
    val palette: Palette = Palette.OR,
    val mode: Mode = Mode.AUTO,
    val flou: Boolean = true,
    /** Le nom de chaque onglet sous son icône, dans la barre du bas (décidé le 16/12/2026). */
    val nomsOnglets: Boolean = true,
    val rappelActif: Boolean = false,
    /** Le rappel a déjà été proposé (à la fin de la première séance). */
    val rappelPropose: Boolean = false,
    /** Heure fixe du rappel en minutes après minuit ; null = heure automatique. */
    val rappelHeureFixe: Int? = null,
    val recitateur: io.github.jibrilfr.fahimtu.audio.Recitateur = io.github.jibrilfr.fahimtu.audio.Recitateur.ALAFASY,
    val surlignerConnus: Boolean = true,
    val traductionsVisibles: Boolean = true,
    /** Téléchargements seulement en Wi-Fi. */
    val wifiSeulement: Boolean = true,
    /** Une fois par jour, demander à GitHub s'il existe une nouvelle version (décision du 17/12/2026). */
    val verifierMisesAJour: Boolean = true,
)

class DepotReglages(context: Context) {
    private val prefs: SharedPreferences = context.getSharedPreferences("reglages", Context.MODE_PRIVATE)

    private val _reglages = MutableStateFlow(lire())
    val reglages: StateFlow<Reglages> = _reglages.asStateFlow()

    val valeur: Reglages get() = _reglages.value

    fun modifier(f: (Reglages) -> Reglages) {
        val r = f(_reglages.value)
        ecrire(r)
        _reglages.value = r
    }

    fun enJson(): JSONObject = JSONObject().apply { prefs.all.forEach { (k, v) -> put(k, v) } }

    fun depuisJson(o: JSONObject) {
        prefs.edit {
            clear()
            o.keys().forEach { k ->
                when (val v = o.get(k)) {
                    // JSON écrit 1.0 comme 1 : la taille de l'arabe doit rester un flottant.
                    is Number if k == "taille_arabe" -> putFloat(k, v.toFloat())
                    is Boolean -> putBoolean(k, v)
                    is Int -> putInt(k, v)
                    is Long -> putInt(k, v.toInt())
                    is Double -> putFloat(k, v.toFloat())
                    is String -> putString(k, v)
                }
            }
        }
        _reglages.value = lire()
    }

    private fun lire() = Reglages(
        onboardingFait = prefs.getBoolean("onboarding_fait", false),
        alphabetConnu = prefs.getBoolean("alphabet_connu", false),
        ongletAlphabet = prefs.getBoolean("onglet_alphabet", true),
        phonetique = prefs.getBoolean("phonetique", true),
        stylePhonetique = enumOu("style_phonetique", StylePhonetique.FRANCAISE),
        objectif = prefs.getInt("objectif", 80),
        rythme = prefs.getInt("rythme", 10),
        modulePluriels = prefs.getBoolean("module_pluriels", false),
        moduleFormes = prefs.getBoolean("module_formes", false),
        traduction = enumOu("traduction", Traduction.HAMIDULLAH),
        tailleArabe = (prefs.all["taille_arabe"] as? Number)?.toFloat() ?: 1f,
        palette = enumOu("palette", Palette.OR),
        mode = enumOu("mode", Mode.AUTO),
        flou = prefs.getBoolean("flou", true),
        nomsOnglets = prefs.getBoolean("noms_onglets", true),
        rappelActif = prefs.getBoolean("rappel_actif", false),
        rappelPropose = prefs.getBoolean("rappel_propose", false),
        rappelHeureFixe = prefs.getInt("rappel_heure_fixe", -1).takeIf { it >= 0 },
        recitateur = enumOu("recitateur", io.github.jibrilfr.fahimtu.audio.Recitateur.ALAFASY),
        surlignerConnus = prefs.getBoolean("surligner_connus", true),
        traductionsVisibles = prefs.getBoolean("traductions_visibles", true),
        wifiSeulement = prefs.getBoolean("wifi_seulement", true),
        verifierMisesAJour = prefs.getBoolean("verifier_mises_a_jour", true),
    )

    private fun ecrire(r: Reglages) = prefs.edit {
        putBoolean("onboarding_fait", r.onboardingFait)
        putBoolean("alphabet_connu", r.alphabetConnu)
        putBoolean("onglet_alphabet", r.ongletAlphabet)
        putBoolean("phonetique", r.phonetique)
        putString("style_phonetique", r.stylePhonetique.name)
        putInt("objectif", r.objectif)
        putInt("rythme", r.rythme)
        putBoolean("module_pluriels", r.modulePluriels)
        putBoolean("module_formes", r.moduleFormes)
        putString("traduction", r.traduction.name)
        putFloat("taille_arabe", r.tailleArabe)
        putString("palette", r.palette.name)
        putString("mode", r.mode.name)
        putBoolean("flou", r.flou)
        putBoolean("noms_onglets", r.nomsOnglets)
        putBoolean("rappel_actif", r.rappelActif)
        putBoolean("rappel_propose", r.rappelPropose)
        putInt("rappel_heure_fixe", r.rappelHeureFixe ?: -1)
        putString("recitateur", r.recitateur.name)
        putBoolean("surligner_connus", r.surlignerConnus)
        putBoolean("traductions_visibles", r.traductionsVisibles)
        putBoolean("wifi_seulement", r.wifiSeulement)
        putBoolean("verifier_mises_a_jour", r.verifierMisesAJour)
    }

    private inline fun <reified E : Enum<E>> enumOu(cle: String, defaut: E): E =
        prefs.getString(cle, null)?.let { n -> enumValues<E>().firstOrNull { it.name == n } } ?: defaut
}
