package io.github.jibrilfr.fahimtu.ui.alphabet

import androidx.activity.compose.BackHandler
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.VolumeUp
import androidx.compose.material.icons.rounded.CloudDownload
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.FilledTonalButton
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateListOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.hapticfeedback.HapticFeedbackType
import androidx.compose.ui.platform.LocalHapticFeedback
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import io.github.jibrilfr.fahimtu.data.Category
import io.github.jibrilfr.fahimtu.data.Word
import io.github.jibrilfr.fahimtu.ui.AppContext
import io.github.jibrilfr.fahimtu.ui.LocalAppContext
import io.github.jibrilfr.fahimtu.ui.Screen
import io.github.jibrilfr.fahimtu.ui.components.ArabicText
import io.github.jibrilfr.fahimtu.ui.components.LARGE_SOUND_BUTTON_SIZE
import io.github.jibrilfr.fahimtu.ui.components.LocalDisplayOptions
import io.github.jibrilfr.fahimtu.ui.components.SoundButton
import io.github.jibrilfr.fahimtu.ui.components.SoundCircle
import io.github.jibrilfr.fahimtu.ui.countLabel
import io.github.jibrilfr.fahimtu.ui.jeux.BoutonChoix
import io.github.jibrilfr.fahimtu.ui.jeux.CadreJeu
import io.github.jibrilfr.fahimtu.ui.jeux.EtatChoix
import java.io.File
import kotlin.random.Random

/** Le nom de la leçon de lecture de mots (étape 3). */
const val TITRE_LECON_MOTS = "Lire de vrais mots du Coran"

/** Une question d'exercice d'alphabet : un son à entendre ou un texte à lire, et des choix. */
data class QAlphabet(
    val son: File?,
    val arabe: String?,
    val consigne: String,
    val choix: List<String>,
    val choixArabes: Boolean,
    val bon: Int,
    val apres: String? = null,
    /** Le mot de la base, pour l'écouter après la réponse (pack son « Mots »). */
    val motId: Int? = null
)

/**
 * Les exercices en cours d'une leçon. Ils restent en mémoire après avoir quitté la leçon : si on revient dans
 * l'heure, on reprend là où on en était au lieu de recommencer à la question 1.
 */
private class Partie(val graine: Long) {
    var index by mutableIntStateOf(0)
    var choisi by mutableStateOf<Int?>(null)
    val justes = mutableStateListOf<Boolean>()
    var moment = System.currentTimeMillis()
    val reponses: Int get() = justes.size
}

private const val DUREE_REPRISE = 60 * 60 * 1000L
private val parties = mutableMapOf<String, Partie>()

private fun partieEnCours(cle: String): Partie? {
    val p = parties[cle] ?: return null
    if (System.currentTimeMillis() - p.moment < DUREE_REPRISE) return p
    parties.remove(cle)
    return null
}

/** Une leçon de l'onglet Alphabet : une famille de lettres, les voyelles et signes, ou la lecture de mots. */
@Composable
fun EcranLeconAlphabet(cle: String) {
    val ctx = LocalAppContext.current
    val acad = LocalDisplayOptions.current.academicPhonetics
    val famille = FAMILLES.firstOrNull { it.cle == cle }
    val cleLecon = famille?.let { cleFamille(it) } ?: if (cle == "voyelles") LECON_VOYELLES else LECON_MOTS
    val lecons by ctx.progress.lessons.collectAsStateWithLifecycle()
    val faite = cleLecon in lecons
    val titre = when {
        famille != null -> "Leçon ${famille.rang} · ${famille.noms(acad)}"
        cle == "voyelles" -> "Voyelles et signes"
        else -> TITRE_LECON_MOTS
    }
    // Le retour du téléphone n'agit ici que si la leçon est au premier plan (pas sous Sons hors ligne).
    val auPremierPlan = ctx.nav.stack.lastOrNull() == Screen.AlphabetLesson(cle)
    var partie by remember { mutableStateOf(partieEnCours(cleLecon)) }
    var enExercices by remember { mutableStateOf(false) }

    fun nouvellePartie() {
        val p = Partie(System.nanoTime())
        parties[cleLecon] = p
        partie = p
        enExercices = true
    }

    val p = partie
    if (enExercices && p != null) {
        val questions = remember(p.graine, acad) {
            val h = Random(p.graine)
            when {
                famille != null -> exercicesFamille(ctx, famille, h, acad)
                cle == "voyelles" -> exercicesVoyelles(h, acad)
                else -> exercicesMots(ctx, h, acad)
            }
        }
        val fini = p.index >= questions.size
        var confirmer by remember { mutableStateOf(false) }
        // La croix ferme la leçon ; le retour ramène à l'explication. Avec des réponses en jeu, on demande d'abord.
        val quitter: () -> Unit = { if (!fini && p.reponses > 0) confirmer = true else ctx.nav.close() }
        BackHandler(enabled = auPremierPlan) {
            when {
                fini -> ctx.nav.close()
                p.reponses > 0 -> confirmer = true
                else -> enExercices = false
            }
        }
        if (confirmer) {
            AlertDialog(
                onDismissRequest = { confirmer = false },
                title = { Text("Arrêter la leçon ?") },
                text = {
                    Text(
                        "Tu as répondu à ${countLabel(p.reponses, "question")} sur ${questions.size}. " +
                            "Si tu reviens dans l’heure, tu reprendras là où tu en es ; plus tard, les exercices recommenceront au début."
                    )
                },
                confirmButton = {
                    TextButton(onClick = {
                        confirmer = false
                        ctx.nav.close()
                    }) { Text("Arrêter") }
                },
                dismissButton = { TextButton(onClick = { confirmer = false }) { Text("Continuer la leçon") } }
            )
        }
        if (fini) {
            FinLecon(
                titre = titre,
                bons = p.justes.count { it },
                total = questions.size,
                graine = p.graine,
                cleLecon = cleLecon,
                dejaFaite = faite,
                recommencer = { nouvellePartie() },
                revoir = {
                    partie = null
                    enExercices = false
                }
            )
        } else {
            Question(titre, questions[p.index], p, questions.size, quitter)
        }
        return
    }

    // ------------------------------------------------------------------ premier écran : l'explication
    CadreJeu(titre, null, { ctx.nav.close() }) {
        Column(Modifier.weight(1f).fillMaxWidth().verticalScroll(rememberScrollState())) {
            when {
                famille != null -> {
                    Text(
                        famille.explication(acad),
                        style = MaterialTheme.typography.bodyLarge,
                        modifier = Modifier.padding(vertical = 8.dp)
                    )
                    famille.lettres.map(::lettre).forEach { CarteLettre(it, acad) }
                }

                cle == "voyelles" -> PageVoyelles(acad)

                else -> PageMots(acad)
            }
        }
        // « Je connais déjà » : la leçon est faite d'un coup. Une leçon faite peut redevenir à faire.
        TextButton(
            onClick = {
                if (faite) {
                    ctx.progress.unmarkLesson(cleLecon)
                    ctx.showMessage("Leçon à refaire")
                } else {
                    ctx.progress.markLessonDone(cleLecon)
                    parties.remove(cleLecon)
                    ctx.showMessage("Leçon marquée comme faite")
                    ctx.nav.close()
                }
            },
            modifier = Modifier.align(Alignment.CenterHorizontally)
        ) {
            Text(
                when {
                    faite -> "Marquer à refaire"
                    famille != null && famille.lettres.size == 1 -> "Je connais déjà cette lettre"
                    famille != null -> "Je connais déjà ces lettres"
                    cle == "voyelles" -> "Je connais déjà ces signes"
                    else -> "Je sais déjà lire ces mots"
                }
            )
        }
        if (p != null && p.reponses > 0) {
            Button(onClick = { enExercices = true }, modifier = Modifier.fillMaxWidth().heightIn(min = 56.dp)) {
                Text("Reprendre à la question ${p.index + 1}", style = MaterialTheme.typography.titleMedium)
            }
            TextButton(onClick = { nouvellePartie() }, modifier = Modifier.fillMaxWidth().padding(bottom = 8.dp)) {
                Text("Recommencer les exercices")
            }
        } else {
            Button(
                onClick = { if (p == null) nouvellePartie() else enExercices = true },
                modifier = Modifier.fillMaxWidth().heightIn(min = 56.dp).padding(bottom = 8.dp)
            ) {
                Text(if (famille != null || cle == "voyelles") "Exercices" else "Commencer", style = MaterialTheme.typography.titleMedium)
            }
        }
    }
}

@Composable
private fun CarteLettre(l: Lettre, acad: Boolean) {
    val ctx = LocalAppContext.current
    // Se met à jour quand le pack des noms est téléchargé ou supprimé.
    val revision by ctx.downloads.diskVersion.collectAsStateWithLifecycle()
    val nomDispo = remember(l.numero, revision) { ctx.sonNom(l) != null }
    // Sans le pack, le rond montre un nuage et mène aux Sons hors ligne (comme le bouton son des mots).
    val ecouterNom = { if (nomDispo) ctx.jouerNom(l) else ctx.openSoundDownloads("noms") }
    Column(
        Modifier.fillMaxWidth().padding(vertical = 8.dp).clip(RoundedCornerShape(28.dp)).background(
            MaterialTheme.colorScheme.surfaceContainerLow
        ).padding(20.dp),
        horizontalAlignment = Alignment.CenterHorizontally
    ) {
        ArabicText(l.arabe, size = 72f, color = MaterialTheme.colorScheme.primary, lineHeightFactor = 1.3f)
        // Le nom de la lettre, avec son rond son : toucher le nom ou le rond le fait entendre.
        Row(verticalAlignment = Alignment.CenterVertically) {
            // Autant de place à gauche que le rond à droite : le nom reste au centre de la carte, sous la lettre.
            Spacer(Modifier.width(48.dp))
            Text(
                l.nom(acad),
                style = MaterialTheme.typography.titleLarge,
                fontWeight = FontWeight.SemiBold,
                modifier = Modifier.clip(RoundedCornerShape(12.dp)).clickable(onClickLabel = "Écouter le nom", onClick = ecouterNom)
                    .padding(horizontal = 6.dp, vertical = 2.dp)
            )
            SoundCircle(
                ecouterNom,
                if (nomDispo) "Écouter le nom « ${l.nom(acad)} »" else "Télécharger les noms des lettres",
                icon = if (nomDispo) Icons.AutoMirrored.Rounded.VolumeUp else Icons.Rounded.CloudDownload
            )
        }
        Text(
            if (l.numero == 1) {
                "Ne se prononce pas seul"
            } else {
                "Se prononce « ${l.son(acad)} »" + (l.precision(acad)?.let { " : $it" } ?: "")
            },
            style = MaterialTheme.typography.bodyMedium,
            color = MaterialTheme.colorScheme.onSurfaceVariant
        )
        Text(
            l.astuce(acad),
            style = MaterialTheme.typography.bodyMedium,
            textAlign = TextAlign.Center,
            modifier = Modifier.padding(vertical = 8.dp)
        )
        // Les sons : la lettre avec a, i, ou. Chaque bouton dit ce qu'il joue.
        Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(6.dp)) {
            Voyelle.entries.forEach { v ->
                FilledTonalButton(
                    onClick = { ctx.jouerSyllabe(l, v) },
                    modifier = Modifier.weight(1f),
                    contentPadding = PaddingValues(horizontal = 6.dp)
                ) {
                    Icon(Icons.AutoMirrored.Rounded.VolumeUp, null, Modifier.size(16.dp))
                    Spacer(Modifier.size(4.dp))
                    ArabicText(l.syllabe(v), size = 20f)
                    Spacer(Modifier.size(4.dp))
                    Text(l.transcription(v, acad), maxLines = 1, softWrap = false)
                }
            }
        }
        // Les formes : la lettre change selon sa place dans le mot.
        Spacer(Modifier.height(12.dp))
        Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceEvenly) {
            listOf("seule" to l.isolee, "début" to l.debut, "milieu" to l.milieu, "fin" to l.fin).forEach { (nom, forme) ->
                Column(horizontalAlignment = Alignment.CenterHorizontally) {
                    ArabicText(forme, size = 32f)
                    Text(nom, style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                }
            }
        }
        if (!l.lieeApres) {
            Text(
                "Ne s’attache jamais à la lettre qui suit : la lettre d’après reprend sa forme de début de mot.",
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
                textAlign = TextAlign.Center,
                modifier = Modifier.padding(top = 10.dp)
            )
        }
    }
}

/** Un exemple de la page des voyelles ; [son] : la syllabe ba, bi ou bou du pack Alphabet. */
private data class Exemple(val arabe: String, val fr: String, val acad: String, val son: Voyelle? = null)

@Composable
private fun Section(titre: String, texte: String, exemples: List<Exemple>, acad: Boolean) {
    val ctx = LocalAppContext.current
    val b = lettre(2)
    Column(
        Modifier.fillMaxWidth().padding(vertical = 8.dp).clip(RoundedCornerShape(24.dp)).background(
            MaterialTheme.colorScheme.surfaceContainerLow
        ).padding(18.dp)
    ) {
        Text(titre, style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.SemiBold)
        Text(texte, style = MaterialTheme.typography.bodyMedium, modifier = Modifier.padding(vertical = 6.dp))
        Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceEvenly) {
            exemples.forEach { e ->
                val lu = if (acad) e.acad else e.fr
                Column(horizontalAlignment = Alignment.CenterHorizontally) {
                    ArabicText(e.arabe, size = 34f)
                    val v = e.son
                    if (v != null) {
                        // Le haut-parleur porte le son qu'il joue : on sait lequel joue quoi.
                        FilledTonalButton(
                            onClick = { ctx.jouerSyllabe(b, v) },
                            contentPadding = PaddingValues(horizontal = 12.dp),
                            modifier = Modifier.widthIn(min = 72.dp)
                        ) {
                            Icon(Icons.AutoMirrored.Rounded.VolumeUp, null, Modifier.size(16.dp))
                            Spacer(Modifier.width(4.dp))
                            Text(lu)
                        }
                    } else {
                        Text(lu, style = MaterialTheme.typography.labelLarge)
                    }
                }
            }
        }
    }
}

@Composable
private fun PageVoyelles(acad: Boolean) {
    Text(
        "En arabe, on écrit surtout les consonnes. Les voyelles sont de petits signes au-dessus ou au-dessous des lettres : le Coran les écrit toutes.",
        style = MaterialTheme.typography.bodyLarge,
        modifier = Modifier.padding(vertical = 8.dp)
    )
    Section(
        "Les voyelles courtes",
        styler(
            "Fatha (un trait dessus) : a. Kasra (un trait dessous) : i. Damma (un petit ${ar("و")} dessus) : {ou}. Touche un son pour l’entendre.",
            acad
        ),
        listOf(Exemple("بَ", "ba", "ba", Voyelle.A), Exemple("بِ", "bi", "bi", Voyelle.I), Exemple("بُ", "bou", "bu", Voyelle.OU)),
        acad
    )
    Section(
        "Les voyelles longues",
        styler("Fatha suivie de ${ar("ا")} : {â}. Kasra suivie de ${ar("ي")} : {î}. Damma suivie de ${ar("و")} : {oû}.", acad),
        listOf(Exemple("بَا", "bâ", "bā"), Exemple("بِي", "bî", "bī"), Exemple("بُو", "boû", "bū")),
        acad
    )
    Section(
        "Le soukoun",
        "Un petit rond sur la lettre : pas de voyelle après elle.",
        listOf(Exemple("مِنْ", "min", "min"), Exemple("قُلْ", "qoul", "qul"), Exemple("لَمْ", "lam", "lam")),
        acad
    )
    Section(
        "La shadda",
        "Un petit w sur la lettre : elle est doublée.",
        listOf(Exemple("رَبّ", "rabb", "rabb"), Exemple("ثُمَّ", "thoumma", "ṯumma"), Exemple("كُلّ", "koull", "kull")),
        acad
    )
    Section(
        "Le tanwin",
        "La voyelle doublée en fin de mot : on ajoute un « n ». Avec « an », un alif suit souvent : il ne se prononce pas.",
        listOf(
            Exemple("كِتَابًا", "kitâban", "kitāban"),
            Exemple("كِتَابٍ", "kitâbin", "kitābin"),
            Exemple("كِتَابٌ", "kitâboun", "kitābun")
        ),
        acad
    )
    SignesEnPlus(acad)
}

/** Un signe de la carte « Signes en plus » : le signe, son nom et une phrase simple. */
private data class Signe(val arabe: String, val nomFr: String, val nomAcad: String, val fr: String, val acad: String)

/**
 * Les signes qu'on croise dans les mots du Coran sans les avoir vus dans les leçons (ة, hamza, alif muet…).
 * Placée à la fin des voyelles, juste avant la lecture de mots, et rappelée au début de celle-ci.
 */
@Composable
private fun SignesEnPlus(acad: Boolean) {
    val signes = listOf(
        Signe(
            "ة",
            "tâ' marbouta",
            "tāʾ marbūṭa",
            "Un ${ar("ه")} avec deux points, en fin de mot : il se lit « a ». ${ar("رَحْمَة")} = rahma.",
            "Un ${ar("ه")} avec deux points, en fin de mot : il se lit « a ». ${ar("رَحْمَة")} = raḥma."
        ),
        Signe(
            "ء",
            "hamza",
            "hamza",
            "Un petit arrêt de la voix, comme au milieu de « oh-oh ! ». Souvent posée sur ${ar("ا")}, ${ar("و")} ou ${ar("ي")} : " +
                "${ar("أ")} ${ar("إ")} ${ar("ؤ")} ${ar("ئ")}. ${ar("أَمْر")} = amr.",
            "Un petit arrêt de la voix, comme au milieu de « oh-oh ! ». Souvent posée sur ${ar("ا")}, ${ar("و")} ou ${ar("ي")} : " +
                "${ar("أ")} ${ar("إ")} ${ar("ؤ")} ${ar("ئ")}. ${ar("أَمْر")} = amr."
        ),
        Signe(
            "آ",
            "madda",
            "madda",
            "Un alif coiffé d’une vague : « â » au début d’un mot. ${ar("آيَة")} = âya.",
            "Un alif coiffé d’une vague : « ā » au début d’un mot. ${ar("آيَة")} = āya."
        ),
        Signe(
            "ى",
            "alif maqsoura",
            "alif maqṣūra",
            "Un ${ar("ي")} sans points, en fin de mot : il se lit « â ». ${ar("عَلَى")} = ‘alâ.",
            "Un ${ar("ي")} sans points, en fin de mot : il se lit « ā ». ${ar("عَلَى")} = ʿalā."
        ),
        Signe(
            "ـٰ",
            "petit alif",
            "petit alif",
            "Un petit alif posé sur la lettre : il se lit « â ». ${ar("إِلٰه")} = ilâh.",
            "Un petit alif posé sur la lettre : il se lit « ā ». ${ar("إِلٰه")} = ilāh."
        ),
        Signe(
            "ا",
            "alif muet",
            "alif muet",
            "Un alif qui ne se lit pas : après le « an » du tanwin (${ar("كِتَابًا")} = kitâban) et à la fin de certains verbes (${ar(
                "قَالُوا"
            )} = qâloû).",
            "Un alif qui ne se lit pas : après le « an » du tanwin (${ar("كِتَابًا")} = kitāban) et à la fin de certains verbes (${ar(
                "قَالُوا"
            )} = qālū)."
        ),
        Signe(
            "ٱ",
            "alif wasla",
            "alif waṣla",
            "Un alif avec un petit signe dessus, au début d’un mot : il ne se prononce pas quand on enchaîne avec le mot d’avant. Fréquent dans le Coran.",
            "Un alif avec un petit signe dessus, au début d’un mot : il ne se prononce pas quand on enchaîne avec le mot d’avant. Fréquent dans le Coran."
        )
    )
    Column(
        Modifier.fillMaxWidth().padding(vertical = 8.dp).clip(RoundedCornerShape(24.dp)).background(
            MaterialTheme.colorScheme.surfaceContainerLow
        ).padding(18.dp)
    ) {
        Text("Signes en plus", style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.SemiBold)
        Text(
            "Tu les croiseras dans les mots du Coran.",
            style = MaterialTheme.typography.bodyMedium,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
            modifier = Modifier.padding(top = 2.dp, bottom = 4.dp)
        )
        signes.forEach { s ->
            Row(Modifier.fillMaxWidth().padding(vertical = 6.dp), verticalAlignment = Alignment.CenterVertically) {
                ArabicText(s.arabe, Modifier.width(56.dp), size = 30f, lineHeightFactor = 1.6f)
                Spacer(Modifier.width(8.dp))
                Column(Modifier.weight(1f)) {
                    Text(if (acad) s.nomAcad else s.nomFr, style = MaterialTheme.typography.titleSmall)
                    Text(
                        if (acad) s.acad else s.fr,
                        style = MaterialTheme.typography.bodyMedium,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }
            }
        }
    }
}

/** Premier écran de la lecture de mots : une phrase d'introduction et le rappel des signes en plus. */
@Composable
private fun PageMots(acad: Boolean) {
    Text(
        "Voici de vrais mots du Coran, parmi les plus fréquents. Lis chaque mot, choisis comment il se prononce, puis écoute-le.",
        style = MaterialTheme.typography.bodyLarge,
        modifier = Modifier.padding(vertical = 8.dp)
    )
    SignesEnPlus(acad)
}

// ====================================================================== exercices

private fun exercicesFamille(ctx: AppContext, f: Famille, h: Random, acad: Boolean): List<QAlphabet> {
    val ici = f.lettres.map(::lettre)
    if (ici.size == 1) return exercicesLettreSeule(ctx, ici.first(), h, acad)
    // Les leurres : la famille d'abord, puis les lettres déjà vues, au besoin les suivantes.
    val avant = LETTRES.filter { it.numero < f.lettres.first() }
    val apres = LETTRES.filter { it.numero > f.lettres.last() && it.numero - f.lettres.last() <= 4 }
    // Trois types de questions, autant de chaque : entendre (0), lire (1), retrouver (2).
    val types = List(6) { it % 3 }.shuffled(h)
    val decalage = h.nextInt(3)
    val questions = List(6) { i ->
        val l = ici[i % ici.size]
        // Chaque lettre avec des voyelles différentes : jamais deux fois la même question.
        val v = Voyelle.entries[(i / ici.size + decalage) % 3]
        // En écriture française, la lettre forte porte sa précision (« ta (t appuyé) ») : ت et ط restent distincts.
        val lu = l.transcriptionPrecise(v, acad)
        // Jamais deux choix qui s'écrivent pareil.
        val vus = mutableSetOf(lu)
        val leurres = (ici.filter { it != l }.shuffled(h) + avant.shuffled(h) + apres.shuffled(h))
            .filter { vus.add(it.transcriptionPrecise(v, acad)) }.take(3)
        val choix = (leurres + l).shuffled(h)
        val bon = choix.indexOf(l)
        val son = ctx.sonSyllabe(l, v)
        val explication = "${ar(l.syllabe(v))} = « $lu » : ${l.nomPrecis(acad)}, avec ${v.nom} (${v.indice()})."
        when (if (types[i] == 0 && son == null) 2 else types[i]) {
            0 -> QAlphabet(son, null, "Quelle syllabe entends-tu ?", choix.map { it.syllabe(v) }, true, bon, explication)

            1 -> QAlphabet(
                null,
                l.syllabe(v),
                "Comment se lit cette syllabe ?",
                choix.map { it.transcriptionPrecise(v, acad) },
                false,
                bon,
                explication
            )

            else -> QAlphabet(null, null, "Où lis-tu « $lu » ?", choix.map { it.syllabe(v) }, true, bon, explication)
        }
    }
    return questions.shuffled(h)
}

/** Le petit signe de la voyelle, en mots. */
private fun Voyelle.indice() = when (this) {
    Voyelle.A -> "un trait dessus"
    Voyelle.I -> "un trait dessous"
    Voyelle.OU -> "un petit ${ar("و")} dessus"
}

/**
 * La leçon du alif n'a qu'une lettre : les questions portent sur la voyelle qu'il porte (أَ, إِ, أُ),
 * chacune une seule fois, sans leurres pris dans des lettres pas encore vues.
 */
private fun exercicesLettreSeule(ctx: AppContext, l: Lettre, h: Random, acad: Boolean): List<QAlphabet> = Voyelle.entries.flatMap { v ->
    val ordre = Voyelle.entries.shuffled(h)
    val bon = ordre.indexOf(v)
    val lu = l.transcription(v, acad)
    val explication = "${ar(l.syllabe(v))} = « $lu » : ${v.nom} (${v.indice()}), avec la hamza sur le alif."
    val son = ctx.sonSyllabe(l, v)
    val ordre2 = Voyelle.entries.shuffled(h)
    listOf(
        if (son != null) {
            QAlphabet(son, null, "Quelle syllabe entends-tu ?", ordre.map { l.syllabe(it) }, true, bon, explication)
        } else {
            QAlphabet(null, null, "Où lis-tu « $lu » ?", ordre.map { l.syllabe(it) }, true, bon, explication)
        },
        QAlphabet(
            null,
            l.syllabe(v),
            "Comment se lit cette syllabe ?",
            ordre2.map { l.transcription(it, acad) },
            false,
            ordre2.indexOf(v),
            explication
        )
    )
}.shuffled(h)

private fun exercicesVoyelles(h: Random, acad: Boolean): List<QAlphabet> {
    // L'arabe, sa lecture (française, académique) et l'explication montrée après la réponse.
    val items = listOf(
        listOf("بَ", "ba", "ba", "Fatha, un trait dessus : a."),
        listOf("بِ", "bi", "bi", "Kasra, un trait dessous : i."),
        listOf("بُ", "bou", "bu", "Damma, un petit ${ar("و")} dessus : {ou}."),
        listOf("بَا", "bâ", "bā", "Fatha suivie de ${ar("ا")} : {â}, un « a » long."),
        listOf("بِي", "bî", "bī", "Kasra suivie de ${ar("ي")} : {î}, un « i » long."),
        listOf("بُو", "boû", "bū", "Damma suivie de ${ar("و")} : {oû}, un « {ou} » long."),
        listOf("مِنْ", "min", "min", "Le soukoun sur ${ar("ن")} : pas de voyelle après."),
        listOf("رَبّ", "rabb", "rabb", "La shadda sur ${ar("ب")} : la lettre est doublée."),
        listOf("كِتَابٌ", "kitâboun", "kitābun", "Le tanwin en fin de mot : la damma doublée se lit « {ou}n »."),
        listOf("قُلْ", "qoul", "qul", "Damma sur ${ar("ق")}, puis soukoun sur ${ar("ل")} : pas de voyelle après."),
        listOf("نُورٌ", "noûroun", "nūrun", "${ar("و")} allonge le « {ou} », puis le tanwin ajoute « {ou}n »."),
        listOf("دِينِ", "dîni", "dīni", "${ar("ي")} allonge le « i », puis une kasra : « i ».")
    )
    val lu = { item: List<String> -> if (acad) item[2] else item[1] }
    return items.shuffled(h).take(8).map { item ->
        val autres = items.filter { it != item }.map(lu).shuffled(h).take(3)
        val choix = (autres + lu(item)).shuffled(h)
        QAlphabet(
            null,
            item[0],
            "Comment se lit ceci ?",
            choix,
            false,
            choix.indexOf(lu(item)),
            apres = "${ar(item[0])} = « ${lu(item)} ». ${styler(item[3], acad)}"
        )
    }
}

/** Les signes de la carte « Signes en plus » qu'on peut trouver dans les mots à lire (ة, hamza, madda, ى, petit alif). */
private const val SIGNES_EN_PLUS = "\u0629\u0621\u0623\u0625\u0622\u0624\u0626\u0649\u0670"

/** Les lettres et signes vus dans les leçons, et ceux de la carte « Signes en plus » : un mot n'utilise qu'eux. */
private val SIGNES_CONNUS: Set<Char> = (
    LETTRES.map { it.arabe.first() } + SIGNES_EN_PLUS.toList() +
        // fatha, damma, kasra, soukoun, les trois tanwin, shadda
        "\u064E\u064F\u0650\u0652\u064B\u064C\u064D\u0651".toList()
    ).toSet()

/** Le mot ne contient que des signes déjà présentés ; ى seulement en fin de mot (là où il se lit « â »). */
private fun lisible(arabe: String): Boolean {
    if (!arabe.all { it in SIGNES_CONNUS }) return false
    val i = arabe.indexOf('ى')
    return i < 0 || i == arabe.lastIndex
}

/** Lire de vrais mots : des noms fréquents de la liste de vocabulaire, à lire puis à écouter. */
private fun exercicesMots(ctx: AppContext, h: Random, acad: Boolean): List<QAlphabet> {
    val lu = { m: Word -> if (acad) m.academicPhonetic else m.frenchPhonetic }
    val mots = ctx.database.words
        .filter { it.category == Category.NOUN && (it.tier ?: 999) <= 80 && lu(it).isNotBlank() && lisible(it.arabic) }
        .distinctBy(lu)
    // Les mots sans signe en plus d'abord : on commence par le plus simple.
    val tires = mots.shuffled(h).take(10).sortedBy { m -> m.arabic.any { it in SIGNES_EN_PLUS } }
    return tires.map { m ->
        val autres = mots.filter { it.id != m.id }.shuffled(h).take(3)
        val choix = (autres + m).shuffled(h)
        QAlphabet(
            null,
            m.arabic,
            "Comment se lit ce mot ?",
            choix.map(lu),
            false,
            choix.indexOf(m),
            apres = "${ar(m.arabic)} = ${lu(m)} : « ${m.meaning} »",
            motId = m.id
        )
    }
}

@Composable
private fun Question(titre: String, q: QAlphabet, p: Partie, total: Int, quitter: () -> Unit) {
    val ctx = LocalAppContext.current
    val retour = LocalHapticFeedback.current
    LaunchedEffect(p.index) { if (p.choisi == null) q.son?.let { ctx.player.playFile(it) } }
    CadreJeu(titre, p.index / total.toFloat(), quitter, droite = "${p.index + 1} / $total") {
        Column(Modifier.weight(1f).fillMaxWidth().verticalScroll(rememberScrollState()), horizontalAlignment = Alignment.CenterHorizontally) {
            Spacer(Modifier.height(16.dp))
            if (q.son != null) {
                SoundCircle({ ctx.player.playFile(q.son) }, "Réécouter", size = LARGE_SOUND_BUTTON_SIZE)
            }
            q.arabe?.let { ArabicText(it, size = 60f) }
            Spacer(Modifier.height(8.dp))
            Text(q.consigne, style = MaterialTheme.typography.titleMedium, textAlign = TextAlign.Center)
            Spacer(Modifier.height(16.dp))
            val choisi = p.choisi
            q.choix.forEachIndexed { i, t ->
                val etat = when {
                    choisi == null -> EtatChoix.NEUTRE
                    i == q.bon -> EtatChoix.BON
                    i == choisi -> EtatChoix.FAUX
                    else -> EtatChoix.ETEINT
                }
                BoutonChoix(t, q.choixArabes, etat) {
                    retour.performHapticFeedback(if (i == q.bon) HapticFeedbackType.Confirm else HapticFeedbackType.Reject)
                    p.choisi = i
                    p.justes.add(i == q.bon)
                    p.moment = System.currentTimeMillis()
                }
            }
            if (choisi != null) {
                q.apres?.let {
                    Text(
                        it,
                        textAlign = TextAlign.Center,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                        modifier = Modifier.padding(top = 8.dp)
                    )
                }
                // Le mot lu, récité : on l'entend après avoir répondu (s'il existe dans le pack son « Mots »).
                q.motId?.let { SoundButton(it, Modifier.padding(top = 12.dp), autoPlay = true) }
            }
        }
        if (p.choisi != null) {
            Button(
                onClick = {
                    p.index++
                    p.choisi = null
                    p.moment = System.currentTimeMillis()
                },
                modifier = Modifier.fillMaxWidth().heightIn(min = 56.dp).padding(bottom = 8.dp)
            ) {
                Text(if (p.choisi == q.bon) "Bien joué !" else "Continuer")
            }
        }
    }
}

/**
 * L'écran de score. Tout juste : la leçon est enregistrée dès l'arrivée ici (même si on sort par « retour »).
 * Sinon : « Recommencer », « Revoir la leçon », et plus discret « Valider quand même ».
 */
@Composable
private fun FinLecon(
    titre: String,
    bons: Int,
    total: Int,
    graine: Long,
    cleLecon: String,
    dejaFaite: Boolean,
    recommencer: () -> Unit,
    revoir: () -> Unit
) {
    val ctx = LocalAppContext.current
    val toutJuste = bons == total
    LaunchedEffect(graine) {
        parties.remove(cleLecon)
        if (toutJuste) ctx.progress.markLessonDone(cleLecon)
    }
    CadreJeu(titre, 1f, { ctx.nav.close() }) {
        Column(
            Modifier.weight(1f).fillMaxWidth(),
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.Center
        ) {
            Text("$bons / $total", style = MaterialTheme.typography.displayMedium, color = MaterialTheme.colorScheme.primary)
            Spacer(Modifier.height(8.dp))
            Text(
                if (toutJuste) "Bravo, leçon faite !" else "Pas encore validée",
                style = MaterialTheme.typography.titleLarge,
                textAlign = TextAlign.Center
            )
            Text(
                when {
                    toutJuste -> "Tout est juste."
                    dejaFaite -> "Il faut $total bonnes réponses sur $total pour valider. Cette leçon reste marquée comme faite."
                    else -> "Il faut $total bonnes réponses sur $total pour valider la leçon. Encore un essai ?"
                },
                style = MaterialTheme.typography.bodyLarge,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
                textAlign = TextAlign.Center,
                modifier = Modifier.padding(top = 8.dp, start = 16.dp, end = 16.dp)
            )
        }
        if (toutJuste) {
            Button(onClick = { ctx.nav.close() }, modifier = Modifier.fillMaxWidth().heightIn(min = 56.dp).padding(bottom = 8.dp)) {
                Text("Continuer")
            }
        } else {
            Button(onClick = recommencer, modifier = Modifier.fillMaxWidth().heightIn(min = 56.dp)) { Text("Recommencer") }
            OutlinedButton(onClick = revoir, modifier = Modifier.fillMaxWidth().heightIn(min = 48.dp).padding(top = 8.dp)) {
                Text("Revoir la leçon")
            }
            if (dejaFaite) {
                TextButton(onClick = { ctx.nav.close() }, modifier = Modifier.fillMaxWidth().padding(bottom = 8.dp)) { Text("Fermer") }
            } else {
                TextButton(
                    onClick = {
                        ctx.progress.markLessonDone(cleLecon)
                        ctx.showMessage("Leçon marquée comme faite")
                        ctx.nav.close()
                    },
                    modifier = Modifier.fillMaxWidth().padding(bottom = 8.dp)
                ) { Text("Valider quand même") }
            }
        }
    }
}
