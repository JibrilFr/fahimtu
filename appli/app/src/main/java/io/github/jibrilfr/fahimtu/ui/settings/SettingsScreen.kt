package io.github.jibrilfr.fahimtu.ui.settings

import android.Manifest
import android.content.pm.PackageManager
import android.os.Build
import androidx.activity.BackEventCompat
import androidx.activity.compose.PredictiveBackHandler
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.annotation.StringRes
import androidx.compose.animation.AnimatedContent
import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.Spring
import androidx.compose.animation.core.spring
import androidx.compose.animation.core.tween
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.slideInHorizontally
import androidx.compose.animation.slideOutHorizontally
import androidx.compose.animation.togetherWith
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.AutoStories
import androidx.compose.material.icons.rounded.CloudDownload
import androidx.compose.material.icons.rounded.Info
import androidx.compose.material.icons.rounded.Palette
import androidx.compose.material.icons.rounded.School
import androidx.compose.material.icons.rounded.SettingsBackupRestore
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.unit.dp
import androidx.core.content.ContextCompat
import androidx.lifecycle.compose.LifecycleResumeEffect
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import io.github.jibrilfr.fahimtu.AppLog
import io.github.jibrilfr.fahimtu.R
import io.github.jibrilfr.fahimtu.data.AppSettings
import io.github.jibrilfr.fahimtu.data.ImportFailedException
import io.github.jibrilfr.fahimtu.data.ThemeMode
import io.github.jibrilfr.fahimtu.data.Versions
import io.github.jibrilfr.fahimtu.data.readBackupText
import io.github.jibrilfr.fahimtu.reminder.Reminder
import io.github.jibrilfr.fahimtu.ui.AppContext
import io.github.jibrilfr.fahimtu.ui.LocalAppContext
import io.github.jibrilfr.fahimtu.ui.Screen
import io.github.jibrilfr.fahimtu.ui.components.LocalBottomPadding
import io.github.jibrilfr.fahimtu.ui.components.TileGroup
import io.github.jibrilfr.fahimtu.ui.components.TitleBar
import io.github.jibrilfr.fahimtu.ui.pluralText
import java.io.IOException
import java.time.LocalDate
import kotlin.coroutines.cancellation.CancellationException
import kotlin.math.roundToInt
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.NonCancellable
import kotlinx.coroutines.delay
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext

/** The Settings pages, each one opened from the list (like the settings of Pixel phones). */
enum class SettingsSection(@StringRes val titleRes: Int) {
    LEARNING(R.string.settings_section_learning),
    DISPLAY(R.string.settings_section_display),
    QURAN(R.string.settings_section_quran),
    DATA(R.string.settings_section_data),
    ABOUT(R.string.settings_section_about)
}

/** The settings another screen can show: the right page opens and the row blinks (see [openSetting]). */
enum class SettingItem(val section: SettingsSection) {
    GOAL(SettingsSection.LEARNING),
    PACE(SettingsSection.LEARNING),
    PLURALS(SettingsSection.LEARNING),
    VERB_FORMS(SettingsSection.LEARNING),
    ALPHABET_TAB(SettingsSection.LEARNING),
    REMINDER(SettingsSection.LEARNING),
    PALETTE(SettingsSection.DISPLAY),
    THEME_MODE(SettingsSection.DISPLAY),
    ARABIC_SIZE(SettingsSection.DISPLAY),
    QURAN_TEXT_SIZE(SettingsSection.DISPLAY),
    PHONETICS(SettingsSection.DISPLAY),
    TAB_LABELS(SettingsSection.DISPLAY),
    BLUR(SettingsSection.DISPLAY),
    TRANSLATION(SettingsSection.QURAN),
    RECITER(SettingsSection.QURAN),
    AUTO_PLAY_SOUNDS(SettingsSection.QURAN)
}

/** The setting to show the next time the Settings open. Read only once, then forgotten. */
private var requestedSetting: SettingItem? = null

/** Opens the Settings directly on the page of [setting], whose row blinks a few times. */
fun AppContext.openSetting(setting: SettingItem) {
    requestedSetting = setting
    nav.open(Screen.Settings)
}

/**
 * Settings (specification, §11): a list of sections, each one with the summary of its settings;
 * touching a section opens its page, going back returns to the list.
 */
@Composable
fun SettingsScreen(modifier: Modifier = Modifier) {
    val ctx = LocalAppContext.current
    val settings by ctx.settings.settings.collectAsStateWithLifecycle()
    val context = LocalContext.current
    val scope = rememberCoroutineScope()

    fun update(f: (AppSettings) -> AppSettings) = ctx.settings.update(f)

    // Opened by another screen on a specific setting: its page opens, then its row blinks.
    val requested = remember { requestedSetting.also { requestedSetting = null } }
    var section by rememberSaveable { mutableStateOf(requested?.section) }
    var blinking by remember { mutableStateOf<SettingItem?>(null) }
    LaunchedEffect(requested) {
        if (requested == null) return@LaunchedEffect
        delay(350) // the time for the page to show
        repeat(3) {
            blinking = requested
            delay(450)
            blinking = null
            delay(300)
        }
    }
    // Opened directly on a page (shortcut from another screen): going back returns to that screen,
    // not to the list of sections.
    val openedOnPage = rememberSaveable { requested != null }
    // The phone's back first returns from a page to the list. During the gesture, the page follows
    // (it slides a little and fades), like the other screens; releasing closes it, cancelling puts it back.
    val backProgress = remember { Animatable(0f) }
    var fromRightEdge by remember { mutableStateOf(false) }
    LaunchedEffect(section) { if (section != null) backProgress.snapTo(0f) }
    PredictiveBackHandler(enabled = section != null && !openedOnPage) { backEvents ->
        try {
            backEvents.collect { event ->
                fromRightEdge = event.swipeEdge == BackEventCompat.EDGE_RIGHT
                backProgress.snapTo(event.progress)
            }
            // The page leaves from where the gesture left it (no jump back).
            section = null
        } catch (cancelled: CancellationException) {
            scope.launch { backProgress.animateTo(0f, spring(stiffness = Spring.StiffnessMediumLow)) }
            throw cancelled
        }
    }

    var dialog by remember { mutableStateOf<SettingsDialog?>(null) }
    // The messages are shown from the file pickers' callbacks: read here.
    val exportDone = stringResource(R.string.settings_export_done)
    val exportFailed = stringResource(R.string.settings_export_failed)
    val importDone = stringResource(R.string.settings_import_done)
    val importInvalid = stringResource(R.string.settings_import_invalid)
    var backupToImport by remember { mutableStateOf<ParsedBackup?>(null) }

    // ---------------------------------------------------------------- export / import (file chosen by the user)
    // Reading and writing the whole progress takes time after a few months: off the main thread.
    val exportLauncher = rememberLauncherForActivityResult(ActivityResultContracts.CreateDocument("application/json")) { uri ->
        if (uri != null) {
            scope.launch {
                try {
                    withContext(Dispatchers.IO) {
                        val json = ctx.progress.exportJson(ctx.settings.toJson())
                        context.contentResolver.openOutputStream(uri)?.use { it.write(json.toByteArray()) }
                            ?: throw IOException("File could not be opened")
                    }
                    ctx.showMessage(exportDone)
                } catch (e: CancellationException) {
                    throw e
                } catch (e: Exception) {
                    // Any app can provide the file (Drive, a USB key…) and fail its own way: always the same clear message.
                    AppLog.error("Progress not exported", e)
                    ctx.showMessage(exportFailed)
                }
            }
        }
    }
    // The file is read and checked before any question: a bad file is reported right away.
    val importLauncher = rememberLauncherForActivityResult(ActivityResultContracts.OpenDocument()) { uri ->
        if (uri != null) {
            scope.launch {
                val backup = withContext(Dispatchers.IO) {
                    readBackup {
                        context.contentResolver.openInputStream(uri)?.use { readBackupText(it) }
                            ?: throw IOException("File could not be opened")
                    }
                }
                if (backup == null) {
                    ctx.showMessage(importInvalid)
                } else {
                    backupToImport = backup
                }
            }
        }
    }

    // ---------------------------------------------------------------- reminder and notifications
    // Without notifications, the switch must not look on: it is checked each time the screen comes back.
    var notificationsAllowed by remember { mutableStateOf(Reminder.notificationsAllowed(context)) }
    // The user wanted the reminder, but notifications are off: it is turned on as soon as they come back.
    var reminderPending by remember { mutableStateOf(false) }

    fun enableReminder() {
        reminderPending = false
        update { it.copy(reminderEnabled = true, reminderOffered = true) }
        Reminder.schedule(context)
    }
    LifecycleResumeEffect(Unit) {
        notificationsAllowed = Reminder.notificationsAllowed(context)
        if (reminderPending && notificationsAllowed) enableReminder()
        onPauseOrDispose {}
    }
    val permissionLauncher = rememberLauncherForActivityResult(ActivityResultContracts.RequestPermission()) { granted ->
        notificationsAllowed = Reminder.notificationsAllowed(context)
        if (granted && notificationsAllowed) enableReminder() else reminderPending = true
    }

    fun toggleReminder(on: Boolean) {
        if (!on) {
            reminderPending = false
            update { it.copy(reminderEnabled = false, reminderOffered = true) }
            Reminder.schedule(context)
            return
        }
        notificationsAllowed = Reminder.notificationsAllowed(context)
        when {
            notificationsAllowed -> enableReminder()

            // Android 13 and later: the permission is requested; a permanent refusal answers "no" right away.
            Build.VERSION.SDK_INT >= 33 &&
                ContextCompat.checkSelfPermission(context, Manifest.permission.POST_NOTIFICATIONS) != PackageManager.PERMISSION_GRANTED ->
                permissionLauncher.launch(Manifest.permission.POST_NOTIFICATIONS)

            // Notifications turned off in the phone's settings: only the user can turn them back on.
            else -> reminderPending = true
        }
    }
    val reminderShown = settings.reminderEnabled && notificationsAllowed
    // A database query: only when the time may have changed, not on every frame.
    val reminderTime = remember(settings.reminderFixedTime, reminderShown) { Reminder.timeOfDay(context) }
    val reminderTimeText = stringResource(R.string.settings_reminder_time, reminderTime / 60, "%02d".format(reminderTime % 60))
    val arabicPercent = (settings.arabicSize * 100).roundToInt()

    Column(modifier.fillMaxSize()) {
        TitleBar(
            stringResource(section?.titleRes ?: R.string.settings_title),
            onBack = { if (section != null && !openedOnPage) section = null else ctx.nav.close() }
        )
        AnimatedContent(
            targetState = section,
            transitionSpec = {
                // Towards a page: it comes from the right; back to the list: from the left.
                // After a back gesture started from the right edge, the page keeps going left, on the finger's side.
                val towardsPage = targetState != null
                val s = if (!towardsPage && fromRightEdge && backProgress.value > 0f) -1 else 1
                (slideInHorizontally(tween(260)) { if (towardsPage) it / 5 else -s * it / 5 } + fadeIn(tween(220))) togetherWith
                    (slideOutHorizontally(tween(200)) { if (towardsPage) -it / 5 else s * it / 5 } + fadeOut(tween(120)))
            },
            label = "section"
        ) { page ->
            Column(
                Modifier.fillMaxSize()
                    .graphicsLayer {
                        // Only a section page follows the back gesture (the list stays in place).
                        val p = if (page != null) backProgress.value else 0f
                        if (p > 0f) {
                            translationX = (if (fromRightEdge) -1f else 1f) * p * size.width / 8f
                            alpha = 1f - 0.4f * p
                        }
                    }
                    .verticalScroll(rememberScrollState())
                    .padding(horizontal = 16.dp).padding(top = 8.dp, bottom = LocalBottomPadding.current + 16.dp),
                verticalArrangement = Arrangement.spacedBy(16.dp)
            ) {
                when (page) {
                    null -> SettingsSectionList(
                        settings = settings,
                        reminderShown = reminderShown,
                        reminderTimeText = reminderTimeText,
                        arabicPercent = arabicPercent,
                        onOpenSection = { section = it }
                    )

                    SettingsSection.LEARNING -> LearningSettingsPage(
                        settings = settings,
                        blinking = blinking,
                        reminderShown = reminderShown,
                        reminderTimeText = reminderTimeText,
                        notificationsOff = (settings.reminderEnabled || reminderPending) && !notificationsAllowed,
                        onUpdate = ::update,
                        onToggleReminder = ::toggleReminder,
                        onOpenDialog = { dialog = it }
                    )

                    SettingsSection.DISPLAY -> DisplaySettingsPage(
                        settings = settings,
                        blinking = blinking,
                        arabicPercent = arabicPercent,
                        onUpdate = ::update,
                        onOpenDialog = { dialog = it }
                    )

                    SettingsSection.QURAN -> QuranSettingsPage(
                        settings = settings,
                        blinking = blinking,
                        onUpdate = ::update,
                        onOpenDialog = { dialog = it }
                    )

                    SettingsSection.DATA -> DataSettingsPage(
                        onExport = { exportLauncher.launch("fahimtu-progression-${LocalDate.now()}.json") },
                        onImport = { importLauncher.launch(arrayOf("application/json", "application/octet-stream", "text/plain")) }
                    )

                    SettingsSection.ABOUT -> AboutSettingsPage()
                }
            }
        }
    }

    // ---------------------------------------------------------------- dialogs
    SettingsDialogs(dialog = dialog, settings = settings, onUpdate = ::update, onDismiss = { dialog = null })

    backupToImport?.let { backup ->
        ImportBackupDialog(
            backup = backup,
            onDismiss = { backupToImport = null },
            onConfirm = {
                backupToImport = null
                scope.launch {
                    // Once started, the import goes to the end even if the screen is left: never the progress of the
                    // file with the old settings.
                    withContext(NonCancellable) {
                        val settingsFromFile = try {
                            withContext(Dispatchers.IO) { ctx.progress.importJson(backup.json) }
                        } catch (e: ImportFailedException) {
                            // The import happens in one block: if it fails, nothing has been replaced.
                            AppLog.error("Progress not imported", e)
                            ctx.showMessage(importInvalid)
                            return@withContext
                        }
                        settingsFromFile?.let { ctx.settings.loadJson(it) }
                        withContext(Dispatchers.IO) { Reminder.schedule(context) }
                        ctx.showMessage(importDone)
                    }
                }
            }
        )
    }
}

/** The list of sections, each one with the summary of its settings. */
@Composable
private fun SettingsSectionList(
    settings: AppSettings,
    reminderShown: Boolean,
    reminderTimeText: String,
    arabicPercent: Int,
    onOpenSection: (SettingsSection) -> Unit
) {
    val ctx = LocalAppContext.current
    TileGroup {
        val reminder = when {
            !reminderShown -> stringResource(R.string.settings_summary_no_reminder)
            settings.reminderFixedTime == null -> stringResource(R.string.settings_summary_reminder_around, reminderTimeText)
            else -> stringResource(R.string.settings_summary_reminder_at, reminderTimeText)
        }
        TileRow(
            stringResource(SettingsSection.LEARNING.titleRes),
            subtitle = pluralText(R.plurals.settings_summary_learning, settings.pace, settings.goal, settings.pace, reminder),
            icon = Icons.Rounded.School,
            onClick = { onOpenSection(SettingsSection.LEARNING) }
        )
        val theme = when (settings.themeMode) {
            ThemeMode.AUTO -> stringResource(R.string.settings_summary_theme_auto)
            ThemeMode.LIGHT -> stringResource(R.string.settings_summary_theme_light)
            ThemeMode.DARK -> stringResource(R.string.settings_summary_theme_dark)
        }
        TileRow(
            stringResource(SettingsSection.DISPLAY.titleRes),
            subtitle = stringResource(R.string.settings_summary_display, settings.palette.label, theme, arabicPercent),
            icon = Icons.Rounded.Palette,
            onClick = { onOpenSection(SettingsSection.DISPLAY) }
        )
        TileRow(
            stringResource(SettingsSection.QURAN.titleRes),
            subtitle = stringResource(R.string.settings_summary_quran, settings.translation.label, settings.reciter.label),
            icon = Icons.Rounded.AutoStories,
            onClick = { onOpenSection(SettingsSection.QURAN) }
        )
        TileRow(
            stringResource(R.string.settings_offline_sounds),
            subtitle = stringResource(R.string.settings_offline_sounds_summary),
            icon = Icons.Rounded.CloudDownload,
            onClick = { ctx.nav.open(Screen.Downloads) }
        )
    }
    TileGroup {
        TileRow(
            stringResource(SettingsSection.DATA.titleRes),
            subtitle = stringResource(R.string.settings_summary_data),
            icon = Icons.Rounded.SettingsBackupRestore,
            onClick = { onOpenSection(SettingsSection.DATA) }
        )
        TileRow(
            stringResource(SettingsSection.ABOUT.titleRes),
            subtitle = stringResource(R.string.settings_summary_about, Versions.clean(ctx.app.updater.installedVersion)),
            icon = Icons.Rounded.Info,
            onClick = { onOpenSection(SettingsSection.ABOUT) }
        )
    }
}
