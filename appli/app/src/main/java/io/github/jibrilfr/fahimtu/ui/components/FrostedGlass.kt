package io.github.jibrilfr.fahimtu.ui.components

import android.content.BroadcastReceiver
import android.content.Context
import android.content.Intent
import android.content.IntentFilter
import android.os.Build
import android.os.PowerManager
import androidx.compose.foundation.background
import androidx.compose.material3.MaterialTheme
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Shape
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.unit.dp
import androidx.core.content.ContextCompat
import dev.chrisbanes.haze.HazeInput
import dev.chrisbanes.haze.HazeState
import dev.chrisbanes.haze.blur.HazeBlurStyle
import dev.chrisbanes.haze.blur.HazeColorEffect
import dev.chrisbanes.haze.blur.hazeBlur

/** Is the blur possible and wanted? Off in battery saver mode and before Android 12. */
@Composable
fun isBlurEnabled(): Boolean {
    val wanted = LocalDisplayOptions.current.blur
    val powerSave = isPowerSaveMode()
    return wanted && !powerSave && Build.VERSION.SDK_INT >= 31
}

@Composable
private fun isPowerSaveMode(): Boolean {
    val context = LocalContext.current
    val pm = remember { context.getSystemService(Context.POWER_SERVICE) as PowerManager }
    var active by remember { mutableStateOf(pm.isPowerSaveMode) }
    DisposableEffect(context) {
        val receiver = object : BroadcastReceiver() {
            override fun onReceive(c: Context, i: Intent) {
                active = pm.isPowerSaveMode
            }
        }
        ContextCompat.registerReceiver(
            context,
            receiver,
            IntentFilter(PowerManager.ACTION_POWER_SAVE_MODE_CHANGED),
            ContextCompat.RECEIVER_NOT_EXPORTED
        )
        onDispose { context.unregisterReceiver(receiver) }
    }
    return active
}

/**
 * Frosted glass: blurs what passes behind the element (source [hazeState]) and tints it with the surface color.
 * Without blur (setting, battery saver, Android 11 and below), a flat opaque color: simpler and more readable than a
 * transparent background that would show the screen behind, sharp.
 */
@Composable
fun Modifier.frostedGlass(hazeState: HazeState?, shape: Shape, opacity: Float = 0.48f): Modifier {
    val surface = MaterialTheme.colorScheme.surfaceContainer
    val blur = isBlurEnabled() && hazeState != null
    val style = remember(surface, opacity) {
        HazeBlurStyle {
            blurRadius(28.dp)
            noiseFactor(0.08f)
            backgroundColor(surface)
            colorEffects(listOf(HazeColorEffect.tint(surface.copy(alpha = opacity))))
        }
    }
    val clipped = this.clip(shape)
    return if (blur) {
        clipped.hazeBlur(input = HazeInput.Sources(hazeState), style = style)
    } else {
        clipped.background(surface)
    }
}
