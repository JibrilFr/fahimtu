package io.github.jibrilfr.fahimtu.ui.settings

import android.os.Build
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Abc
import androidx.compose.material.icons.rounded.BlurOn
import androidx.compose.material.icons.rounded.DarkMode
import androidx.compose.material.icons.rounded.Palette
import androidx.compose.material.icons.rounded.Title
import androidx.compose.material.icons.rounded.Translate
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Slider
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.semantics.stateDescription
import androidx.compose.ui.unit.dp
import io.github.jibrilfr.fahimtu.R
import io.github.jibrilfr.fahimtu.data.AppSettings
import io.github.jibrilfr.fahimtu.data.PhoneticStyle
import io.github.jibrilfr.fahimtu.data.PhoneticsMode
import io.github.jibrilfr.fahimtu.data.ThemeMode
import io.github.jibrilfr.fahimtu.ui.components.ArabicText
import io.github.jibrilfr.fahimtu.ui.components.TileGroup
import io.github.jibrilfr.fahimtu.ui.components.rememberAppHaptics
import kotlin.math.roundToInt

/** The "Affichage et thème" page: what you see (palette, theme, Arabic size, phonetics, tab labels, blur). */
@Composable
internal fun DisplaySettingsPage(
    settings: AppSettings,
    blinking: SettingItem?,
    arabicPercent: Int,
    onUpdate: ((AppSettings) -> AppSettings) -> Unit,
    onOpenDialog: (SettingsDialog) -> Unit
) {
    val blurSupported = Build.VERSION.SDK_INT >= 31
    val haptics = rememberAppHaptics()
    TileGroup {
        HighlightableSetting(SettingItem.PALETTE, blinking) { highlighted ->
            TileRow(
                stringResource(R.string.settings_palette),
                subtitle = settings.palette.label,
                icon = Icons.Rounded.Palette,
                highlighted = highlighted,
                onClick = { onOpenDialog(SettingsDialog.PALETTE) }
            )
        }
        val themeModeExplanation = when (settings.themeMode) {
            ThemeMode.AUTO -> stringResource(R.string.settings_theme_auto_summary)
            ThemeMode.LIGHT -> stringResource(R.string.settings_theme_light_summary)
            ThemeMode.DARK -> stringResource(R.string.settings_theme_dark_summary)
        }
        HighlightableSetting(SettingItem.THEME_MODE, blinking) { highlighted ->
            val themeModes = listOf(
                stringResource(R.string.settings_theme_auto),
                stringResource(R.string.settings_theme_light),
                stringResource(R.string.settings_theme_dark)
            )
            TileRow(
                stringResource(R.string.settings_theme_mode),
                subtitle = themeModeExplanation,
                icon = Icons.Rounded.DarkMode,
                highlighted = highlighted,
                below = {
                    ChoiceRow(themeModes, settings.themeMode.ordinal) { i ->
                        onUpdate { it.copy(themeMode = ThemeMode.entries[i]) }
                    }
                }
            )
        }
        HighlightableSetting(SettingItem.ARABIC_SIZE, blinking) { highlighted ->
            val percent = stringResource(R.string.common_percent, arabicPercent)
            TileRow(
                stringResource(R.string.settings_arabic_size),
                subtitle = percent,
                icon = Icons.Rounded.Translate,
                highlighted = highlighted,
                below = {
                    Row(
                        Modifier.fillMaxWidth().padding(horizontal = 20.dp).padding(bottom = 8.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Slider(
                            settings.arabicSize,
                            { v ->
                                val size = (v * 20).roundToInt() / 20f
                                if (size != settings.arabicSize) haptics.tick()
                                onUpdate { it.copy(arabicSize = size) }
                            },
                            valueRange = 0.8f..1.6f,
                            steps = 15,
                            // TalkBack would read the position on the bar (« 25 % »): it is given the real size instead.
                            modifier = Modifier.weight(1f).semantics { stateDescription = percent }
                        )
                        Spacer(Modifier.size(12.dp))
                        ArabicText("كِتَاب", size = 22f)
                    }
                }
            )
        }
        HighlightableSetting(SettingItem.PHONETICS, blinking) { highlighted ->
            TileRow(
                stringResource(R.string.settings_phonetics),
                subtitle = stringResource(
                    when (settings.phoneticsMode) {
                        PhoneticsMode.NEVER -> R.string.settings_phonetics_never_summary
                        PhoneticsMode.WITH_ANSWER -> R.string.settings_phonetics_answer_summary
                        PhoneticsMode.ALWAYS -> R.string.settings_phonetics_always_summary
                    }
                ),
                icon = Icons.Rounded.Abc,
                highlighted = highlighted,
                below = {
                    ChoiceRow(PhoneticsMode.entries.map { stringResource(it.labelRes) }, settings.phoneticsMode.ordinal) { i ->
                        onUpdate { it.withPhonetics(PhoneticsMode.entries[i]) }
                    }
                    if (settings.phonetics) {
                        ChoiceRow(PhoneticStyle.entries.map { it.label }, settings.phoneticStyle.ordinal) { i ->
                            onUpdate { it.copy(phoneticStyle = PhoneticStyle.entries[i]) }
                        }
                        // Two words where the two spellings really differ (« ou » / « u », « dj » / « ǧ »).
                        Text(
                            if (settings.phoneticStyle == PhoneticStyle.FRENCH) {
                                stringResource(R.string.settings_phonetics_example_french)
                            } else {
                                stringResource(R.string.settings_phonetics_example_academic)
                            },
                            style = MaterialTheme.typography.bodyMedium,
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                            modifier = Modifier.padding(start = 20.dp, end = 20.dp, bottom = 12.dp)
                        )
                    }
                }
            )
        }
        HighlightableSetting(SettingItem.TAB_LABELS, blinking) { highlighted ->
            TileRow(
                stringResource(R.string.settings_tab_labels),
                subtitle = stringResource(R.string.settings_tab_labels_summary),
                icon = Icons.Rounded.Title,
                highlighted = highlighted,
                checked = settings.tabLabels,
                onCheckedChange = { v -> onUpdate { it.copy(tabLabels = v) } }
            )
        }
        // Decision of 16/12/2026 in the evening: the blur effect joins "Affichage et thème" (no more "Avancé" group).
        HighlightableSetting(SettingItem.BLUR, blinking) { highlighted ->
            TileRow(
                stringResource(R.string.settings_blur),
                subtitle = stringResource(if (!blurSupported) R.string.settings_blur_unsupported else R.string.settings_blur_summary),
                icon = Icons.Rounded.BlurOn,
                highlighted = highlighted,
                // Before Android 12, blur does not exist: the switch must not look on.
                checked = settings.blur && blurSupported,
                onCheckedChange = { v -> onUpdate { it.copy(blur = v) } },
                switchEnabled = blurSupported
            )
        }
    }
}
