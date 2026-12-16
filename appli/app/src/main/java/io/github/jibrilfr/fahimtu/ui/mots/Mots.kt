package io.github.jibrilfr.fahimtu.ui.mots

import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.asPaddingValues
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBars
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Bookmark
import androidx.compose.material.icons.filled.Close
import androidx.compose.material.icons.filled.Search
import androidx.compose.material.icons.outlined.ArrowDropDown
import androidx.compose.material.icons.outlined.School
import androidx.compose.material3.DropdownMenu
import androidx.compose.material3.DropdownMenuItem
import androidx.compose.material3.FilterChip
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.SegmentedButton
import androidx.compose.material3.SegmentedButtonDefaults
import androidx.compose.material3.SingleChoiceSegmentedButtonRow
import androidx.compose.material3.Text
import androidx.compose.material3.TextField
import androidx.compose.material3.TextFieldDefaults
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import io.github.jibrilfr.fahimtu.donnees.Categorie
import io.github.jibrilfr.fahimtu.donnees.Mot
import io.github.jibrilfr.fahimtu.donnees.Recherche
import io.github.jibrilfr.fahimtu.donnees.Statut
import io.github.jibrilfr.fahimtu.revision.Carte
import io.github.jibrilfr.fahimtu.ui.Ecran
import io.github.jibrilfr.fahimtu.ui.LocalContexte
import io.github.jibrilfr.fahimtu.ui.composants.JaugeMaitrise
import io.github.jibrilfr.fahimtu.ui.composants.PastilleStatut
import io.github.jibrilfr.fahimtu.ui.composants.TexteArabe
import io.github.jibrilfr.fahimtu.ui.composants.TitreEcran
import io.github.jibrilfr.fahimtu.ui.theme.LocalCouleurs

private enum class Selection(val libelle: String) { MES_MOTS("Mes mots"), MA_LISTE("Ma liste"), TOUS("Tous les mots") }

/** Onglet Mots : le dictionnaire (cahier des charges, §7). */
@Composable
fun EcranMots() {
    val ctx = LocalContexte.current
    val cartes by ctx.progression.cartes.collectAsStateWithLifecycle()
    var requete by rememberSaveable { mutableStateOf("") }
    var selection by rememberSaveable { mutableStateOf(Selection.MES_MOTS) }
    var statut by rememberSaveable { mutableStateOf<Statut?>(null) }
    var categorie by rememberSaveable { mutableStateOf<Categorie?>(null) }
    var theme by rememberSaveable { mutableStateOf<String?>(null) }

    val themes = remember(ctx.base) { ctx.base.mots.mapNotNull { it.theme }.distinct().sorted() }
    fun carte(id: Int) = cartes[id] ?: Carte(id)

    val liste = remember(requete, selection, statut, categorie, theme, cartes) {
        if (requete.isNotBlank()) {
            // La recherche cherche toujours dans tout le dictionnaire.
            ctx.base.mots.mapNotNull { m -> Recherche.score(m, requete)?.let { m to it } }
                .sortedWith(compareBy({ it.second }, { it.first.id })).map { it.first }.take(200)
        } else {
            ctx.base.mots.filter { m ->
                val c = carte(m.id)
                val dansSelection = when (selection) {
                    Selection.MES_MOTS -> c.vu || c.garde
                    Selection.MA_LISTE -> c.garde
                    Selection.TOUS -> true
                }
                dansSelection && (statut == null || c.statut == statut) && (categorie == null || m.categorie == categorie) &&
                    (theme == null || m.theme == theme)
            }.let { l -> if (selection == Selection.MA_LISTE) l.sortedBy { carte(it.id).gardeLe } else l }
        }
    }
    val nbSus = cartes.values.count { it.statut == Statut.SU }
    val nbEnCours = cartes.values.count { it.statut == Statut.EN_COURS }
    val nbListe = cartes.values.count { it.garde }

    LazyColumn(
        Modifier.fillMaxSize(),
        contentPadding = PaddingValues(
            start = 16.dp, end = 16.dp,
            top = WindowInsets.statusBars.asPaddingValues().calculateTopPadding() + 16.dp, bottom = 128.dp,
        ),
    ) {
        item { TitreEcran("Mots", Modifier.padding(start = 4.dp, bottom = 16.dp)) }
        item {
            TextField(
                value = requete,
                onValueChange = { requete = it },
                modifier = Modifier.fillMaxWidth(),
                placeholder = { Text("Arabe, français ou phonétique") },
                leadingIcon = { Icon(Icons.Filled.Search, null) },
                trailingIcon = { if (requete.isNotEmpty()) IconButton(onClick = { requete = "" }) { Icon(Icons.Filled.Close, "Effacer") } },
                singleLine = true,
                shape = CircleShape,
                colors = TextFieldDefaults.colors(
                    focusedIndicatorColor = Color.Transparent, unfocusedIndicatorColor = Color.Transparent,
                    focusedContainerColor = MaterialTheme.colorScheme.surfaceContainerHigh,
                    unfocusedContainerColor = MaterialTheme.colorScheme.surfaceContainerHigh,
                ),
            )
            Spacer(Modifier.height(16.dp))
        }
        if (requete.isBlank()) {
            item {
                SingleChoiceSegmentedButtonRow(Modifier.fillMaxWidth()) {
                    Selection.entries.forEachIndexed { i, s ->
                        SegmentedButton(
                            selected = selection == s,
                            onClick = { selection = s },
                            shape = SegmentedButtonDefaults.itemShape(i, Selection.entries.size),
                        ) { Text(s.libelle, maxLines = 1) }
                    }
                }
                Spacer(Modifier.height(12.dp))
            }
            item {
                LazyRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    item { FilterChip(statut == Statut.SU, { statut = if (statut == Statut.SU) null else Statut.SU }, { Text("Sus $nbSus") }) }
                    item {
                        FilterChip(statut == Statut.EN_COURS, { statut = if (statut == Statut.EN_COURS) null else Statut.EN_COURS },
                            { Text("En cours $nbEnCours") })
                    }
                    item {
                        FilterChip(selection == Selection.MA_LISTE, {
                            selection = if (selection == Selection.MA_LISTE) Selection.MES_MOTS else Selection.MA_LISTE
                        }, { Text("Ma liste $nbListe") })
                    }
                    item { Menu("Nature", categorie?.pluriel, Categorie.entries.map { it.pluriel }) { i -> categorie = i?.let { Categorie.entries[it] } } }
                    item { Menu("Thème", theme, themes) { i -> theme = i?.let { themes[it] } } }
                }
                Spacer(Modifier.height(12.dp))
            }
            item { CarteLecon { ctx.nav.ouvrir(Ecran.LeconPetitsMots) } }
        }
        if (liste.isEmpty()) {
            item {
                Text(
                    when {
                        requete.isNotBlank() -> "Aucun mot ne correspond."
                        selection == Selection.MA_LISTE -> "Ta liste est vide. Touche « Garder » sur un mot pour l'y ranger."
                        selection == Selection.MES_MOTS -> "Tu n'as encore vu aucun mot. Lance ta première séance depuis l'Accueil, ou regarde « Tous les mots »."
                        else -> "Aucun mot avec ces filtres."
                    },
                    Modifier.padding(vertical = 32.dp, horizontal = 8.dp),
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                )
            }
        }
        items(liste, key = { it.id }) { m -> LigneMot(m, carte(m.id)) { ctx.nav.ouvrir(Ecran.Fiche(m.id)) } }
    }
}

@Composable
private fun Menu(titre: String, choix: String?, options: List<String>, choisir: (Int?) -> Unit) {
    var ouvert by remember { mutableStateOf(false) }
    Box {
        FilterChip(
            selected = choix != null,
            onClick = { ouvert = true },
            label = { Text(choix ?: titre) },
            trailingIcon = { Icon(Icons.Outlined.ArrowDropDown, null) },
        )
        DropdownMenu(ouvert, { ouvert = false }) {
            DropdownMenuItem({ Text("Tous") }, { choisir(null); ouvert = false })
            options.forEachIndexed { i, o -> DropdownMenuItem({ Text(o) }, { choisir(i); ouvert = false }) }
        }
    }
}

@Composable
private fun CarteLecon(ouvrir: () -> Unit) {
    Row(
        Modifier.fillMaxWidth().padding(bottom = 12.dp).clip(RoundedCornerShape(20.dp))
            .background(MaterialTheme.colorScheme.secondaryContainer).clickable(onClick = ouvrir).padding(16.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Icon(Icons.Outlined.School, null, tint = MaterialTheme.colorScheme.onSecondaryContainer)
        Spacer(Modifier.width(12.dp))
        Column(Modifier.weight(1f)) {
            Text("Les petits mots collés", style = MaterialTheme.typography.titleSmall, color = MaterialTheme.colorScheme.onSecondaryContainer)
            Text("وَ et · بِ par · ال le · ـهُمْ eux…", style = MaterialTheme.typography.bodyMedium,
                color = MaterialTheme.colorScheme.onSecondaryContainer)
        }
    }
}

@Composable
fun LigneMot(m: Mot, carte: Carte, onClick: () -> Unit) {
    Row(
        Modifier.fillMaxWidth().clip(RoundedCornerShape(16.dp)).clickable(onClick = onClick).padding(vertical = 10.dp, horizontal = 8.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Box(Modifier.widthIn(min = 96.dp, max = 128.dp), contentAlignment = Alignment.Center) {
            TexteArabe(m.arabe, taille = 26f, couleur = LocalCouleurs.current.nature(m.categorie))
        }
        Spacer(Modifier.width(12.dp))
        Column(Modifier.weight(1f)) {
            Text(m.sens, style = MaterialTheme.typography.bodyLarge, maxLines = 2, overflow = TextOverflow.Ellipsis)
            Text("n° ${m.rang} · ${m.occurrences} fois", style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant)
        }
        Spacer(Modifier.width(8.dp))
        Column(horizontalAlignment = Alignment.End, verticalArrangement = Arrangement.spacedBy(6.dp)) {
            Row(verticalAlignment = Alignment.CenterVertically) {
                if (carte.garde) Icon(Icons.Filled.Bookmark, "Dans ma liste", Modifier.size(16.dp), tint = MaterialTheme.colorScheme.primary)
                PastilleStatut(carte.statut)
            }
            if (carte.statut != Statut.NOUVEAU) JaugeMaitrise(carte.maitrise)
        }
    }
}
