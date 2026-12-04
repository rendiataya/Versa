package com.metrolist.shared.ui.components

import androidx.compose.foundation.Canvas
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.size
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.Slider
import androidx.compose.material3.SliderColors
import androidx.compose.material3.SliderState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.alpha
import androidx.compose.ui.draw.drawBehind
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.unit.dp

private val VersaSliderLilac = Color(0xFFC9B8FF)
private val VersaSliderCream = Color(0xFFF4F3EE)

/**
 * The one Versa slider: thin 4 dp track (white 14%), lilac fill, cream 15 dp knob with a lilac
 * glow. Same parameters as Material's state-based Slider so call sites swap in directly;
 * [colors], [thumb] and [track] are accepted for compatibility and ignored.
 */
@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun VersaSlider(
    state: SliderState,
    onValueChange: (Float) -> Unit = { state.value = it },
    modifier: Modifier = Modifier,
    enabled: Boolean = true,
    onValueChangeFinished: (() -> Unit)? = null,
    @Suppress("UNUSED_PARAMETER") colors: SliderColors? = null,
    interactionSource: MutableInteractionSource? = null,
    @Suppress("UNUSED_PARAMETER") thumb: (@Composable (SliderState) -> Unit)? = null,
    @Suppress("UNUSED_PARAMETER") track: (@Composable (SliderState) -> Unit)? = null,
) {
    val source = interactionSource ?: remember { MutableInteractionSource() }
    Slider(
        state = state,
        onValueChange = onValueChange,
        modifier = modifier.alpha(if (enabled) 1f else 0.4f),
        enabled = enabled,
        onValueChangeFinished = onValueChangeFinished,
        interactionSource = source,
        thumb = { VersaSliderThumb() },
        track = { s -> VersaSliderTrack(s) },
    )
}

@Composable
private fun VersaSliderThumb() {
    Box(
        Modifier
            .size(15.dp)
            .drawBehind {
                val r = size.minDimension
                drawCircle(
                    brush = Brush.radialGradient(listOf(VersaSliderLilac.copy(alpha = 0.65f), Color.Transparent), center = center, radius = r * 1.3f),
                    radius = r * 1.3f,
                )
                drawCircle(VersaSliderCream, radius = r / 2f)
            },
    )
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
private fun VersaSliderTrack(state: SliderState) {
    val range = state.valueRange
    val span = (range.endInclusive - range.start).takeIf { it > 0f } ?: 1f
    val fraction = ((state.value - range.start) / span).coerceIn(0f, 1f)
    Canvas(Modifier.fillMaxWidth().height(4.dp)) {
        val h = size.height
        val radius = CornerRadius(h / 2f, h / 2f)
        drawRoundRect(Color.White.copy(alpha = 0.14f), cornerRadius = radius)
        val w = size.width * fraction
        if (w > 0f) drawRoundRect(VersaSliderLilac, topLeft = Offset.Zero, size = Size(w, h), cornerRadius = radius)
    }
}
