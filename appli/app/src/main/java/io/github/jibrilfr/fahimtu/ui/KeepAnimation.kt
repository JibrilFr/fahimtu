package io.github.jibrilfr.fahimtu.ui

import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.FastOutSlowInEasing
import androidx.compose.animation.core.spring
import androidx.compose.animation.core.tween
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.shadow
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.semantics.clearAndSetSemantics
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.style.TextDirection
import androidx.compose.ui.unit.IntOffset
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import io.github.jibrilfr.fahimtu.ui.components.frostedGlass
import io.github.jibrilfr.fahimtu.ui.theme.ArabicFont
import kotlin.math.roundToInt
import kotlinx.coroutines.launch

/**
 * The kept word flies to the Words tab, in a small label. If the bottom bar is hidden, a glass mini pill with the
 * Words icon (and its name, if the names are shown) appears at the exact place of the tab: the word dives into it, it
 * bounces then fades out (about one second). Nothing here catches touches.
 */
@Composable
internal fun FlyingWordAnimation(ctx: AppContext, word: FlyingWord, origin: Offset, showLabels: Boolean) {
    val target = ctx.wordsTabBounds
    if (target == null) {
        LaunchedEffect(word.id) { ctx.flyingWords.remove(word) }
        return
    }
    val density = LocalDensity.current
    val flight = remember { Animatable(0f) }
    val pill = remember { Animatable(0f) }
    val bounce = remember { Animatable(1f) }
    LaunchedEffect(word.id) {
        if (word.toPill) launch { pill.animateTo(1f, spring(dampingRatio = 0.6f, stiffness = 700f)) }
        flight.animateTo(1f, tween(560, easing = FastOutSlowInEasing))
        if (word.toPill) {
            bounce.snapTo(1.2f)
            bounce.animateTo(1f, spring(dampingRatio = 0.35f, stiffness = 600f))
            pill.animateTo(0f, tween(220))
        } else {
            ctx.wordsTabBounce++
        }
        ctx.flyingWords.remove(word)
    }

    val a = word.from - origin
    val b = target.center - origin
    // A curve: the word rises a little before coming down to the tab.
    val top = minOf(a.y, b.y) - with(density) { 120.dp.toPx() }
    val c = Offset((a.x + b.x) / 2f, top)

    Box(Modifier.fillMaxSize().clearAndSetSemantics { }) {
        if (word.toPill) {
            Box(
                Modifier
                    .offset { IntOffset((target.left - origin.x).roundToInt(), (target.top - origin.y).roundToInt()) }
                    .size(with(density) { target.width.toDp() }, with(density) { target.height.toDp() })
                    .graphicsLayer {
                        val s = pill.value * bounce.value
                        scaleX = s
                        scaleY = s
                        alpha = pill.value.coerceIn(0f, 1f)
                    }
                    .shadow(6.dp, CircleShape)
                    .frostedGlass(null, CircleShape)
                    .border(0.5.dp, MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.6f), CircleShape),
                contentAlignment = Alignment.Center
            ) { WordsPillContent(showLabels, capsuleColors().second) }
        }
        Text(
            word.arabic,
            style = TextStyle(fontFamily = ArabicFont, fontSize = 20.sp, lineHeight = 30.sp, textDirection = TextDirection.Rtl),
            color = MaterialTheme.colorScheme.onPrimaryContainer,
            maxLines = 1,
            modifier = Modifier
                .graphicsLayer {
                    val t = flight.value
                    val u = 1f - t
                    val x = u * u * a.x + 2 * u * t * c.x + t * t * b.x
                    val y = u * u * a.y + 2 * u * t * c.y + t * t * b.y
                    translationX = x - size.width / 2f
                    translationY = y - size.height / 2f
                    val s = 1f - 0.6f * t
                    scaleX = s
                    scaleY = s
                    alpha = if (t > 0.8f) ((1f - t) / 0.2f).coerceIn(0f, 1f) else 1f
                }
                .shadow(3.dp, CircleShape)
                .background(MaterialTheme.colorScheme.primaryContainer, CircleShape)
                .padding(horizontal = 12.dp)
        )
    }
}
