package io.github.jibrilfr.fahimtu.ui

import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.Spring
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.spring
import androidx.compose.foundation.border
import androidx.compose.foundation.gestures.awaitEachGesture
import androidx.compose.foundation.gestures.awaitFirstDown
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.interaction.collectIsPressedAsState
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.selection.selectable
import androidx.compose.foundation.selection.selectableGroup
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.text.BasicText
import androidx.compose.foundation.text.TextAutoSize
import androidx.compose.material3.Badge
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.SideEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clipToBounds
import androidx.compose.ui.draw.drawBehind
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Rect
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.drawscope.DrawScope
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.graphics.lerp
import androidx.compose.ui.input.pointer.PointerEventPass
import androidx.compose.ui.input.pointer.PointerInputScope
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.layout.boundsInWindow
import androidx.compose.ui.layout.layout
import androidx.compose.ui.layout.onGloballyPositioned
import androidx.compose.ui.layout.onSizeChanged
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.clearAndSetSemantics
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.IntSize
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.lerp as lerpDp
import androidx.compose.ui.unit.sp
import dev.chrisbanes.haze.HazeState
import io.github.jibrilfr.fahimtu.R
import io.github.jibrilfr.fahimtu.ui.components.frostedGlass
import io.github.jibrilfr.fahimtu.ui.components.rememberAppHaptics
import io.github.jibrilfr.fahimtu.ui.theme.LocalAppColors
import kotlin.math.abs
import kotlin.math.roundToInt

/**
 * The floating bottom bar, a frosted glass pill, with a capsule behind the active tab (specification, §12).
 *
 * - Each tab has a fixed place, of the same width: nothing moves when the tab changes, only the capsule slides
 *   behind the selected tab (icon and name).
 * - The name is written under each icon, all the time (setting « Noms sous les icônes », on by default);
 *   without the names, the bar only has the icons.
 * - Like iOS's « Liquid Glass » bar, the finger can rest anywhere on the bar and slide: the bar grows a little and lights
 *   up under the finger, the capsule fills more of it and follows the finger, then lands on the tab where the finger is
 *   lifted, which opens. A light vibration when the bar is held, a clear one on the tab, held or simply touched
 *   (decision of 20/12/2026).
 * - The Words tab carries a badge: the number of kept words not looked at yet.
 * - When the page scrolls down, the bar becomes compact: a smaller, narrower and shorter pill, with the icons only
 *   ([compaction], from 0 = expanded to 1 = compact, animated by the shell). The tab names are still read by TalkBack.
 */
@Composable
fun FloatingTabBar(
    tabs: List<Tab>,
    selected: Tab,
    onSelect: (Tab) -> Unit,
    hazeState: HazeState,
    wordsBadge: Int,
    modifier: Modifier = Modifier,
    showLabels: Boolean = true,
    /** Incremented when a kept word lands on the Words tab: the icon makes a small bounce. */
    wordsBounce: Int = 0,
    /** The place of the Words tab in the window: that is where the kept words fly to. */
    onWordsTabLayout: (Rect) -> Unit = {},
    /** 0 = expanded bar, 1 = compact bar (while scrolling down). */
    compaction: Float = 0f
) {
    val density = LocalDensity.current
    val haptics = rememberAppHaptics()
    val n = tabs.size.coerceAtLeast(1)
    var barSize by remember { mutableStateOf(IntSize.Zero) }
    val tabWidth: Dp = with(density) { (barSize.width / n).toDp() }
    // The drag reads the current width: it changes while the bar becomes compact, without cutting the gesture.
    val currentTabWidth by rememberUpdatedState(tabWidth)
    val selectedIndex = tabs.indexOf(selected).coerceAtLeast(0)
    val c = compaction
    // The names fold and fade out with the compaction: never any names in the compact bar.
    val labelFold = c.coerceIn(0f, 1f)
    val labelsVisible = showLabels && labelFold < 0.999f

    // Finger held on the bar: its horizontal position (null otherwise).
    var finger by remember { mutableStateOf<Dp?>(null) }
    var hovered by remember { mutableStateOf<Tab?>(null) }

    // Where the light is: it fades out where the finger was lifted.
    var lightX by remember { mutableStateOf(0.dp) }

    fun tabUnder(x: Dp): Tab = if (currentTabWidth <= 0.dp) selected else tabs[(x / currentTabWidth).toInt().coerceIn(0, tabs.lastIndex)]

    // Position of the capsule, in number of tabs from the left (0 = first tab).
    val f = finger
    val target = if (f != null && tabWidth > 0.dp) {
        (f / tabWidth - 0.5f).coerceIn(0f, (n - 1).toFloat())
    } else {
        selectedIndex.toFloat()
    }
    // While dragging, the capsule sticks to the finger.
    val stick = spring<Float>(dampingRatio = Spring.DampingRatioNoBouncy, stiffness = Spring.StiffnessHigh, visibilityThreshold = 0.001f)
    // The "squeezed" capsule: the leading edge goes faster than the trailing one, it stretches a little during the
    // trip and gets its shape back when it arrives.
    var previous by remember { mutableFloatStateOf(target) }
    val toRight = target >= previous
    SideEffect { previous = target }
    val fast = spring<Float>(dampingRatio = Spring.DampingRatioNoBouncy, stiffness = 700f, visibilityThreshold = 0.001f)
    val slow = spring<Float>(dampingRatio = Spring.DampingRatioNoBouncy, stiffness = 260f, visibilityThreshold = 0.001f)
    val left by animateFloatAsState(
        target,
        if (f != null) {
            stick
        } else if (toRight) {
            slow
        } else {
            fast
        },
        label = "left"
    )
    val right by animateFloatAsState(
        target + 1f,
        if (f != null) {
            stick
        } else if (toRight) {
            fast
        } else {
            slow
        },
        label = "right"
    )
    val lifted by animateFloatAsState(if (f != null) 1f else 0f, spring(stiffness = Spring.StiffnessMediumLow), label = "lifted")
    val currentSelected by rememberUpdatedState(selected)
    val currentOnSelect by rememberUpdatedState(onSelect)
    val barPadding = lerpDp(6.dp, COMPACT_PADDING, c)
    // On the light bar, already almost white, a light of the accent color: white would not show.
    val lightColor = if (LocalAppColors.current.isDark) {
        Color.White.copy(alpha = 0.16f)
    } else {
        MaterialTheme.colorScheme.primaryContainer.copy(alpha = 0.75f)
    }
    val shape = CircleShape
    val (capsuleColor, selectedColor) = capsuleColors()

    Box(
        modifier
            .widthIn(max = MAX_TAB_WIDTH * n + 12.dp)
            // Expanded: the whole allowed width; compact: just the room of the icons (the shell centers it).
            .layout { measurable, constraints ->
                val compact = (COMPACT_TAB_WIDTH * n + COMPACT_PADDING * 2).roundToPx().coerceAtMost(constraints.maxWidth)
                val width = (constraints.maxWidth + (compact - constraints.maxWidth) * c).roundToInt()
                    .coerceIn(constraints.minWidth, constraints.maxWidth)
                val p = measurable.measure(constraints.copy(minWidth = width, maxWidth = width))
                layout(p.width, p.height) { p.place(0, 0) }
            }
            .graphicsLayer {
                scaleX = 1f + HELD_GROWTH * lifted
                scaleY = 1f + HELD_GROWTH * lifted
            }
            // A more opaque tint than the ordinary glass: a colored area passing below (button, card) no longer makes
            // the unselected icons unreadable.
            .frostedGlass(hazeState, shape, opacity = BAR_OPACITY)
            .border(0.5.dp, MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.6f), shape)
            .drawBehind { heldLight((lightX + barPadding).toPx(), lifted, lightColor) }
            .padding(barPadding)
            .pointerInput(tabs) {
                detectHold(
                    onStart = { x ->
                        finger = x.toDp()
                        lightX = x.toDp()
                        hovered = tabUnder(x.toDp())
                        haptics.tick()
                    },
                    onMove = { x ->
                        finger = x.toDp()
                        lightX = x.toDp()
                        hovered = tabUnder(x.toDp())
                    },
                    onEnd = { released ->
                        val end = finger?.let { tabUnder(it) }
                        finger = null
                        hovered = null
                        if (released) {
                            haptics.click()
                            if (end != null && end != currentSelected) currentOnSelect(end)
                        }
                    }
                )
            }
    ) {
        Row(
            Modifier.fillMaxWidth().onSizeChanged { barSize = it }
                // The capsule, drawn at the real width of the tabs: it follows the bar as it becomes compact.
                .drawBehind {
                    val l = size.width / n
                    val x = l * left
                    val w = l * (right - left).coerceAtLeast(0f)
                    // Held, the capsule takes part of the margin of the bar, on all sides.
                    val grow = (barPadding * CAPSULE_GROWTH).toPx() * lifted
                    drawRoundRect(
                        capsuleColor.copy(alpha = 1f - 0.25f * lifted),
                        topLeft = Offset(x - grow, -grow),
                        size = Size(w + 2 * grow, size.height + 2 * grow),
                        cornerRadius = CornerRadius(minOf(w, size.height) / 2f + grow)
                    )
                }
                .selectableGroup(),
            verticalAlignment = Alignment.CenterVertically
        ) {
            tabs.forEach { tab ->
                val active = tab == selected
                val tabName = tab.label
                val emphasized = if (f != null) tab == hovered else active
                val color = if (emphasized) selectedColor else MaterialTheme.colorScheme.onSurfaceVariant
                // Visual feedback on press: the tab sinks a little (no rectangular ripple in the pill).
                val interactions = remember { MutableInteractionSource() }
                val pressed by interactions.collectIsPressedAsState()
                val pressScale by animateFloatAsState(
                    if (pressed && f == null) 0.9f else 1f,
                    spring(stiffness = Spring.StiffnessMedium),
                    label = "press"
                )
                Column(
                    Modifier
                        .weight(1f)
                        .heightIn(min = lerpDp(if (showLabels) HEIGHT_WITH_LABELS else HEIGHT_WITHOUT_LABELS, COMPACT_HEIGHT, c))
                        .then(
                            if (tab == Tab.WORDS) {
                                Modifier.onGloballyPositioned { onWordsTabLayout(it.boundsInWindow()) }
                            } else {
                                Modifier
                            }
                        )
                        // Tab role and "selected" state for TalkBack; the name is read only once.
                        .selectable(selected = active, interactionSource = interactions, indication = null, role = Role.Tab) {
                            haptics.click()
                            onSelect(tab)
                        }
                        // The name is always read, even when it is not written (compact bar or without names).
                        .semantics { contentDescription = tabName }
                        .graphicsLayer {
                            scaleX = pressScale
                            scaleY = pressScale
                        }
                        .padding(horizontal = 2.dp, vertical = lerpDp(6.dp, 4.dp, c)),
                    horizontalAlignment = Alignment.CenterHorizontally,
                    verticalArrangement = Arrangement.Center
                ) {
                    Box {
                        val bounce = remember { Animatable(1f) }
                        if (tab == Tab.WORDS) {
                            LaunchedEffect(wordsBounce) {
                                if (wordsBounce > 0) {
                                    bounce.snapTo(1.3f)
                                    bounce.animateTo(1f, spring(dampingRatio = 0.35f, stiffness = 500f))
                                }
                            }
                        }
                        TabIcon(
                            tab,
                            color,
                            Modifier.graphicsLayer {
                                scaleX = bounce.value
                                scaleY = bounce.value
                            },
                            size = lerpDp(ICON_SIZE, COMPACT_ICON_SIZE, c)
                        )
                        if (tab == Tab.WORDS && wordsBadge > 0) {
                            CountBadge(wordsBadge, Modifier.align(Alignment.TopEnd).offset(x = 10.dp, y = (-6).dp))
                        }
                    }
                    if (labelsVisible) TabLabel(tab, color, emphasized, Modifier.collapseVertically(labelFold))
                }
            }
        }
    }
}

/**
 * The finger held on the bar: after a short moment without moving, or as soon as it slides sideways. A quick touch is left
 * to the tab under the finger. Positions are horizontal, in pixels; [onEnd]: false if the gesture was cancelled.
 */
private suspend fun PointerInputScope.detectHold(onStart: (Float) -> Unit, onMove: (Float) -> Unit, onEnd: (released: Boolean) -> Unit) {
    awaitEachGesture {
        val down = awaitFirstDown(requireUnconsumed = false)
        var x = down.position.x
        var touching = true
        withTimeoutOrNull(HOLD_MS) {
            while (true) {
                val change = awaitPointerEvent().changes.firstOrNull { it.id == down.id }
                if (change == null || !change.pressed) {
                    touching = false
                    break
                }
                x = change.position.x
                if (abs(x - down.position.x) > viewConfiguration.touchSlop) break
            }
        }
        if (!touching) return@awaitEachGesture
        onStart(x)
        var released = false
        try {
            while (true) {
                // Before the tabs: once the bar is held, they no longer see the finger (no touch counted twice).
                val change = awaitPointerEvent(PointerEventPass.Initial).changes.firstOrNull { it.id == down.id } ?: break
                change.consume()
                if (!change.pressed) {
                    released = true
                    break
                }
                onMove(change.position.x)
            }
        } finally {
            onEnd(released)
        }
    }
}

/** The bar lights up a little when it is held, more around the finger ([x]), very diffuse. */
private fun DrawScope.heldLight(x: Float, strength: Float, color: Color) {
    if (strength <= 0.001f) return
    val light = color.copy(alpha = color.alpha * strength)
    drawRect(light.copy(alpha = light.alpha * 0.25f))
    val radius = size.height * 2.2f
    drawRect(Brush.radialGradient(listOf(light, light.copy(alpha = 0f)), Offset(x, size.height / 2f), radius))
}

/** The name under the icon of a tab (TalkBack reads the name of the tab itself, not this text). */
@Composable
private fun TabLabel(tab: Tab, color: Color, emphasized: Boolean, modifier: Modifier = Modifier) {
    Column(modifier.clearAndSetSemantics { }, horizontalAlignment = Alignment.CenterHorizontally) {
        Spacer(Modifier.height(2.dp))
        val style = MaterialTheme.typography.labelMedium
        BasicText(
            tab.label,
            style = style.copy(
                color = color,
                fontWeight = if (emphasized) FontWeight.SemiBold else FontWeight.Medium,
                textAlign = TextAlign.Center
            ),
            maxLines = 1,
            softWrap = false,
            // With a large font, the name shrinks a little rather than overflowing (5 tabs on 360 dp).
            autoSize = TextAutoSize.StepBased(minFontSize = 8.sp, maxFontSize = style.fontSize, stepSize = 0.5.sp)
        )
    }
}

/** Folds vertically (from 0 = whole to 1 = no height left) while fading: the names when the bar becomes compact. */
private fun Modifier.collapseVertically(f: Float): Modifier = this
    .clipToBounds()
    .layout { measurable, constraints ->
        val p = measurable.measure(constraints.copy(minHeight = 0))
        layout(p.width, (p.height * (1f - f)).roundToInt()) { p.place(0, 0) }
    }
    .graphicsLayer { alpha = (1f - 2f * f).coerceIn(0f, 1f) }

/**
 * The content of the "Keep" mini pill (bottom bar hidden): the Words icon, and its name below if the names are shown,
 * at the same size and the same place as in the tab (the pill has the exact size of the tab).
 */
@Composable
internal fun WordsPillContent(showLabels: Boolean, color: Color, modifier: Modifier = Modifier) {
    Column(
        modifier.padding(horizontal = 2.dp, vertical = 6.dp),
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.Center
    ) {
        TabIcon(Tab.WORDS, color, size = ICON_SIZE)
        if (showLabels) TabLabel(Tab.WORDS, color, emphasized = true)
    }
}

/**
 * The capsule of the selected tab and the color of its icon. In dark mode, the accent container. In light mode, the
 * container alone was too pale on the glass (especially in Gold): the capsule takes a bit of the primary color, and the
 * icon is in the primary color, barely darkened to stay readable on the capsule (contrast ≥ 4.5:1).
 */
@Composable
internal fun capsuleColors(): Pair<Color, Color> {
    val c = MaterialTheme.colorScheme
    return if (LocalAppColors.current.isDark) {
        c.primaryContainer to c.onPrimaryContainer
    } else {
        lerp(c.primaryContainer, c.primary, 0.16f) to lerp(c.primary, c.onPrimaryContainer, 0.35f)
    }
}

/** Opacity of the bar's glass tint (0.48 for the ordinary glass). */
private const val BAR_OPACITY = 0.72f

/** A touch longer than this holds the bar. */
private const val HOLD_MS = 200L

/** Held: how much the bar grows, and the share of its margin that the capsule takes. */
private const val HELD_GROWTH = 0.035f
private const val CAPSULE_GROWTH = 0.6f

private val ICON_SIZE = 24.dp
private val HEIGHT_WITH_LABELS = 56.dp
private val HEIGHT_WITHOUT_LABELS = 48.dp

/** The compact bar: smaller, tighter tabs, with slightly smaller icons. */
private val COMPACT_HEIGHT = 40.dp
private val COMPACT_TAB_WIDTH = 50.dp
private val COMPACT_PADDING = 4.dp
private val COMPACT_ICON_SIZE = 22.dp

/** Maximum width of a tab: on a large screen, the bar does not stretch from one edge to the other. */
private val MAX_TAB_WIDTH = 80.dp

/** The number badge of the Words tab: the kept words not looked at yet. */
@Composable
private fun CountBadge(n: Int, modifier: Modifier = Modifier) {
    val text = if (n > 99) stringResource(R.string.app_badge_max) else "$n"
    val description = pluralText(R.plurals.cd_app_new_kept_words, n, n)
    Badge(
        modifier.clearAndSetSemantics { contentDescription = description },
        containerColor = MaterialTheme.colorScheme.primary,
        contentColor = MaterialTheme.colorScheme.onPrimary
    ) { Text(text) }
}
