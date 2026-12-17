package io.github.jibrilfr.fahimtu.ui.onboarding

import androidx.activity.compose.BackHandler
import androidx.compose.animation.AnimatedContent
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.slideInHorizontally
import androidx.compose.animation.slideOutHorizontally
import androidx.compose.animation.togetherWith
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.safeDrawingPadding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.selection.selectable
import androidx.compose.foundation.selection.selectableGroup
import androidx.compose.foundation.selection.toggleable
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.ArrowBack
import androidx.compose.material.icons.rounded.Check
import androidx.compose.material3.Button
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.clearAndSetSemantics
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.heading
import androidx.compose.ui.semantics.paneTitle
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextDirection
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import io.github.jibrilfr.fahimtu.FahimtuApp
import io.github.jibrilfr.fahimtu.audio.Downloads
import io.github.jibrilfr.fahimtu.data.WordDatabase
import io.github.jibrilfr.fahimtu.ui.composants.TexteArabe
import io.github.jibrilfr.fahimtu.ui.theme.PoliceArabe
import java.util.Locale
import kotlin.math.ceil

/**
 * Premier lancement (cahier des charges, §5) : bienvenue, puis des questions directes, et pour finir
 * le téléchargement des sons.
 */
@Composable
fun EcranOnboarding(app: FahimtuApp, base: WordDatabase) {
    var etape by rememberSaveable { mutableIntStateOf(0) }
    var alphabetConnu by rememberSaveable { mutableStateOf<Boolean?>(null) }
    var phonetique by rememberSaveable { mutableStateOf<Boolean?>(null) }
    var objectif by rememberSaveable { mutableStateOf<Int?>(null) }
    var rythme by rememberSaveable { mutableStateOf<Int?>(null) }
    var pluriels by rememberSaveable { mutableStateOf(false) }
    var formes by rememberSaveable { mutableStateOf(false) }

    val paliers = remember(base) {
        listOf(80, 90, 95).associateWith { p -> base.words.count { (it.tier ?: 999) <= p } }
    }
    val derniere = 6

    fun terminer() {
        app.settings.update {
            it.copy(
                onboardingDone = true,
                alphabetKnown = alphabetConnu == true,
                alphabetTab = alphabetConnu != true,
                phonetics = phonetique ?: (alphabetConnu != true),
                goal = objectif ?: 80,
                pace = rythme ?: 10,
                pluralsModule = pluriels,
                formsModule = formes
            )
        }
    }

    BackHandler(enabled = etape > 0) { etape-- }

    Column(Modifier.fillMaxSize().safeDrawingPadding()) {
        // La barre du haut apparaît en fondu en quittant l'écran de bienvenue.
        AnimatedVisibility(visible = etape > 0, enter = fadeIn(), exit = fadeOut()) {
            Row(Modifier.fillMaxWidth().padding(8.dp), verticalAlignment = Alignment.CenterVertically) {
                IconButton(onClick = { if (etape > 0) etape-- }) { Icon(Icons.AutoMirrored.Rounded.ArrowBack, "Retour") }
                Spacer(Modifier.weight(1f))
                Points((etape - 1).coerceAtLeast(0), derniere)
                Spacer(Modifier.weight(1f))
                Spacer(Modifier.width(48.dp))
            }
        }
        AnimatedContent(
            targetState = etape,
            transitionSpec = {
                val sens = if (targetState > initialState) 1 else -1
                slideInHorizontally { it * sens } togetherWith slideOutHorizontally { -it * sens }
            },
            modifier = Modifier.weight(1f),
            label = "etape"
        ) { e ->
            when (e) {
                0 -> Bienvenue(paliers[80] ?: 451) { etape = 1 }

                // Une réponse = un appui, qui passe à l'étape suivante. Rien n'est coché d'avance.
                1 -> Question(
                    e,
                    derniere,
                    "Tu connais déjà l’alphabet arabe ?",
                    "Non : un onglet Alphabet apparaît pour l’apprendre. Modifiable à tout moment.",
                    options = listOf(
                        Option("Oui, je sais le lire", null, alphabetConnu == true) {
                            alphabetConnu = true
                            etape = 2
                        },
                        Option("Non, pas encore", null, alphabetConnu == false) {
                            alphabetConnu = false
                            etape = 2
                        }
                    )
                )

                2 -> Question(
                    e,
                    derniere,
                    "Afficher la phonétique ?",
                    "La phonétique, c’est l’arabe écrit avec nos lettres : كِتَاب se lit « kitâb ». Elle s’affiche avec la réponse, jamais quand tu dois deviner.",
                    options = listOf(
                        Option("Oui", "Ex. : kitâb", phonetique == true, recommande = alphabetConnu == false) {
                            phonetique = true
                            etape = 3
                        },
                        Option("Non", "L’arabe seul", phonetique == false) {
                            phonetique = false
                            etape = 3
                        }
                    )
                )

                3 -> Question(
                    e,
                    derniere,
                    "Ton objectif",
                    "Les mots les plus fréquents d’abord : les premiers rapportent le plus.",
                    options = listOf(80, 90, 95).map { p ->
                        val mots = paliers[p] ?: 0
                        Option(
                            "Comprendre $p % du texte du Coran",
                            "${milliers(mots)} mots à apprendre · ${duree(mots, 10)} à 10 mots par jour",
                            objectif == p,
                            recommande = p == 80
                        ) {
                            objectif = p
                            etape = 4
                        }
                    }
                )

                4 -> Question(
                    e,
                    derniere,
                    "Ton rythme",
                    "Nouveaux mots par jour. C’est un objectif, pas une limite.",
                    options = listOf(5, 10, 15).map { r ->
                        Option(
                            "$r mots par jour",
                            "Objectif atteint en ${duree(paliers[objectif ?: 80] ?: 0, r)}",
                            rythme == r,
                            recommande = r == 10
                        ) {
                            rythme = r
                            etape = 5
                        }
                    }
                )

                5 -> Question(
                    e,
                    derniere,
                    "Aller plus loin ? (facultatif)",
                    "Ce n’est pas de la grammaire : tu apprends juste à reconnaître ces formes quand tu les vois dans le Coran. " +
                        "Elles s’ajoutent à tes séances, aux jeux et à la fiche des mots. Tu pourras changer d’avis dans les Réglages.",
                    // Le sens de lecture est forcé de gauche à droite (« singulier → pluriel », comme on lit le français),
                    // et chaque mot arabe est isolé (⁨…⁩) pour ne pas être remis dans l'ordre arabe.
                    options = listOf(
                        Option(
                            "Les pluriels",
                            "cœur → cœurs",
                            pluriels,
                            coche = true,
                            exemple = "⁨قَلْب⁩ → ⁨قُلُوب⁩",
                            mention = "+ le jeu Pluriels"
                        ) { pluriels = !pluriels },
                        Option(
                            "Les formes des verbes",
                            "il a dit → il dit, dis !",
                            formes,
                            coche = true,
                            exemple = "⁨قَالَ⁩ → ⁨يَقُولُ⁩, ⁨قُلْ⁩",
                            mention = "+ le jeu Formes"
                        ) { formes = !formes }
                    ),
                    bouton = "Continuer",
                    continuer = { etape = 6 }
                )

                else -> {
                    // Les packs Alphabet et Noms des lettres seulement pour ceux qui apprennent à lire ; la taille vient du catalogue.
                    val packs = remember(alphabetConnu) {
                        app.downloads.catalog.value.filter { (it.id != "alphabet" && it.id != "noms") || alphabetConnu != true }
                    }
                    val taille = Downloads.formatSize(packs.sumOf { it.size })
                    val attendreWifi = remember { app.settings.current.wifiOnly && !app.downloads.isOnWifi() }
                    Question(
                        e,
                        derniere,
                        "Télécharger les sons pour le hors ligne ?",
                        (if (packs.any { it.id == "alphabet" }) "Les lettres de l’alphabet et les mots récités" else "Les mots récités") +
                            ", environ $taille. Sinon : Réglages → Sons hors ligne, quand tu veux.",
                        options = listOf(
                            Option(
                                "Oui, télécharger",
                                // « Wi-Fi uniquement » est actif par défaut : sans Wi-Fi, on attend au lieu d'utiliser le forfait.
                                if (attendreWifi) {
                                    "Pas de Wi-Fi pour l’instant : ça commencera tout seul dès que tu seras en Wi-Fi"
                                } else {
                                    "En arrière-plan, pendant que tu commences"
                                },
                                false,
                                recommande = true
                            ) {
                                packs.forEach { app.downloads.downloadPack(it) }
                                terminer()
                            },
                            Option("Plus tard", null, false) { terminer() }
                        )
                    )
                }
            }
        }
    }
}

/** 1074 → « 1 074 » (espace des milliers, comme en français). */
private fun milliers(n: Int): String = String.format(Locale.FRANCE, "%,d", n).replace(' ', ' ')

private fun duree(mots: Int, rythme: Int): String {
    val jours = ceil(mots / rythme.toDouble()).toInt()
    return when {
        jours < 14 -> "$jours jours"
        jours < 60 -> "${ceil(jours / 7.0).toInt()} semaines environ"
        else -> "${ceil(jours / 30.0).toInt()} mois environ"
    }
}

@Composable
private fun Bienvenue(mots80: Int, continuer: () -> Unit) {
    // Le bouton reste fixé en bas (comme « Continuer ») : en paysage, le reste défile au-dessus.
    Column(Modifier.fillMaxSize().padding(horizontal = 28.dp)) {
        Column(
            Modifier.weight(1f).fillMaxWidth().verticalScroll(rememberScrollState()).padding(vertical = 28.dp),
            verticalArrangement = Arrangement.Center,
            horizontalAlignment = Alignment.CenterHorizontally
        ) {
            TexteArabe("فَهِمْتُ", taille = 64f, couleur = MaterialTheme.colorScheme.primary)
            Text("Fahimtu", style = MaterialTheme.typography.headlineMedium, fontWeight = FontWeight.SemiBold)
            Text("« j’ai compris »", color = MaterialTheme.colorScheme.onSurfaceVariant)
            Spacer(Modifier.height(40.dp))
            Text(
                "$mots80 mots suffisent pour comprendre 80 % des mots du Coran",
                style = MaterialTheme.typography.headlineSmall,
                textAlign = TextAlign.Center
            )
        }
        Button(onClick = continuer, modifier = Modifier.fillMaxWidth().padding(vertical = 16.dp).heightIn(min = 56.dp)) {
            Text("Commencer", style = MaterialTheme.typography.titleMedium)
        }
    }
}

private class Option(
    val titre: String,
    val detail: String?,
    val choisi: Boolean,
    val coche: Boolean = false,
    val recommande: Boolean = false,
    /** Un exemple en arabe, affiché en grand au-dessus du détail. */
    val exemple: String? = null,
    /** Une petite mention sous le détail (ex. : « + le jeu Pluriels »). */
    val mention: String? = null,
    val action: () -> Unit
)

@Composable
private fun Question(
    numero: Int,
    total: Int,
    titre: String,
    sousTitre: String,
    options: List<Option>,
    bouton: String? = null,
    continuer: () -> Unit = {}
) {
    // TalkBack annonce l'étape à chaque changement d'écran : « Étape 3 sur 6 : Ton objectif ».
    Column(Modifier.fillMaxSize().padding(horizontal = 24.dp).semantics { paneTitle = "Étape $numero sur $total : $titre" }) {
        Column(Modifier.weight(1f).verticalScroll(rememberScrollState())) {
            Spacer(Modifier.height(24.dp))
            Text(
                titre,
                style = MaterialTheme.typography.headlineMedium,
                fontWeight = FontWeight.SemiBold,
                modifier = Modifier.semantics { heading() }
            )
            Spacer(Modifier.height(12.dp))
            Text(sousTitre, style = MaterialTheme.typography.bodyLarge, color = MaterialTheme.colorScheme.onSurfaceVariant)
            Spacer(Modifier.height(32.dp))
            // Les choix uniques forment un groupe (boutons radio) ; les cases à cocher restent indépendantes.
            Column(if (options.none { it.coche }) Modifier.selectableGroup() else Modifier) {
                options.forEach { o ->
                    CarteOption(o)
                    Spacer(Modifier.height(12.dp))
                }
            }
        }
        // Seule la question à cases à cocher (modules) a un bouton pour valider.
        if (bouton != null) {
            Button(
                onClick = continuer,
                modifier = Modifier.fillMaxWidth().padding(vertical = 16.dp).heightIn(min = 56.dp)
            ) { Text(bouton, style = MaterialTheme.typography.titleMedium) }
        }
    }
}

@Composable
private fun CarteOption(o: Option) {
    val c = MaterialTheme.colorScheme
    val forme = RoundedCornerShape(24.dp)
    // Rôle et état pour TalkBack : case à cocher (cochée ou non) ou bouton radio (sélectionné ou non).
    val action = if (o.coche) {
        Modifier.toggleable(value = o.choisi, role = Role.Checkbox, onValueChange = { o.action() })
    } else {
        Modifier.selectable(selected = o.choisi, role = Role.RadioButton, onClick = o.action)
    }
    Row(
        Modifier
            .fillMaxWidth()
            .clip(forme)
            .background(if (o.choisi) c.primaryContainer else c.surfaceContainerLow)
            // Un liseré sur les cartes non choisies : elles se détachent du fond, même en clair.
            .border(if (o.choisi) 2.dp else 1.dp, if (o.choisi) c.primary else c.outlineVariant, forme)
            .then(action)
            .padding(20.dp),
        verticalAlignment = Alignment.CenterVertically
    ) {
        Column(Modifier.weight(1f)) {
            if (o.recommande) {
                Text(
                    "Recommandé",
                    Modifier.padding(bottom = 4.dp).clip(CircleShape).background(c.primary).padding(horizontal = 8.dp, vertical = 2.dp),
                    color = c.onPrimary,
                    style = MaterialTheme.typography.labelSmall
                )
            }
            Text(o.titre, style = MaterialTheme.typography.titleMedium, color = if (o.choisi) c.onPrimaryContainer else c.onSurface)
            if (o.exemple != null) {
                Text(
                    o.exemple,
                    // L'arabe est lu par TalkBack via le détail français, plus utile à un débutant.
                    Modifier.padding(vertical = 2.dp).clearAndSetSemantics {},
                    color = if (o.choisi) c.onPrimaryContainer else c.onSurface,
                    style = TextStyle(fontFamily = PoliceArabe, fontSize = 24.sp, lineHeight = 40.sp, textDirection = TextDirection.Ltr)
                )
            }
            if (o.detail != null) {
                Text(
                    o.detail,
                    style = MaterialTheme.typography.bodyMedium.copy(textDirection = TextDirection.Ltr),
                    color = if (o.choisi) c.onPrimaryContainer else c.onSurfaceVariant
                )
            }
            if (o.mention != null) {
                Text(
                    o.mention,
                    Modifier.padding(top = 4.dp),
                    style = MaterialTheme.typography.labelMedium,
                    color = if (o.choisi) c.onPrimaryContainer else c.primary
                )
            }
        }
        if (o.coche) {
            Box(
                Modifier.size(28.dp)
                    .clip(RoundedCornerShape(8.dp))
                    .background(if (o.choisi) c.primary else c.surfaceContainerLow)
                    // Case vide bien visible : une bordure, pas seulement un fond pâle.
                    .border(2.dp, if (o.choisi) c.primary else c.outline, RoundedCornerShape(8.dp)),
                contentAlignment = Alignment.Center
            ) { if (o.choisi) Icon(Icons.Rounded.Check, null, tint = c.onPrimary, modifier = Modifier.size(18.dp)) }
        }
    }
}

@Composable
private fun Points(actif: Int, total: Int) {
    Row(
        Modifier.clearAndSetSemantics { contentDescription = "Étape ${actif + 1} sur $total" },
        horizontalArrangement = Arrangement.spacedBy(6.dp)
    ) {
        repeat(total) { i ->
            Box(
                Modifier.height(6.dp).width(if (i == actif) 22.dp else 6.dp).clip(CircleShape)
                    .background(if (i <= actif) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.surfaceContainerHighest)
            )
        }
    }
}
