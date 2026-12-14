package me.ammar.flick.ui.components

import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.spring
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.gestures.detectHorizontalDragGestures
import androidx.compose.foundation.gestures.detectTapGestures
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.material3.MaterialTheme
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.hapticfeedback.HapticFeedbackType
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.layout.onSizeChanged
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.platform.LocalHapticFeedback
import androidx.compose.ui.unit.IntOffset
import androidx.compose.ui.unit.dp
import me.ammar.flick.ui.theme.AppSize
import kotlin.math.PI
import kotlin.math.roundToInt
import kotlin.math.sin

/**
 * Wave slider: a static sine-wave track drawn in Canvas, with a pill thumb.
 * The wave is painted only when the value changes, so nothing animates while
 * the slider sits still. The thumb stretches while held.
 */
@Composable
fun WaveSlider(
    value: Float,
    onValueChange: (Float) -> Unit,
    valueRange: ClosedFloatingPointRange<Float>,
    modifier: Modifier = Modifier,
    onValueChangeFinished: (() -> Unit)? = null
) {
    val span = (valueRange.endInclusive - valueRange.start).coerceAtLeast(0.0001f)
    val fraction = ((value - valueRange.start) / span).coerceIn(0f, 1f)

    var dragging by remember { mutableStateOf(false) }
    var widthPx by remember { mutableFloatStateOf(0f) }

    val currentFraction by rememberUpdatedState(fraction)
    val currentOnValueChange by rememberUpdatedState(onValueChange)
    val currentOnFinished by rememberUpdatedState(onValueChangeFinished)

    val density = LocalDensity.current
    val thumbWidthPx = with(density) { AppSize.SliderThumbWidth.toPx() }
    val travel = (widthPx - thumbWidthPx).coerceAtLeast(1f)

    val haptics = LocalHapticFeedback.current
    val thumbScale by animateFloatAsState(
        targetValue = if (dragging) 1.12f else 1f,
        animationSpec = spring(dampingRatio = 0.9f, stiffness = 1200f),
        label = "thumbScale"
    )

    val primary = MaterialTheme.colorScheme.primary
    val track = MaterialTheme.colorScheme.surfaceContainerHighest

    Box(
        modifier = modifier
            .fillMaxWidth()
            .height(48.dp)
            .onSizeChanged { widthPx = it.width.toFloat() }
            .pointerInput(valueRange) {
                detectHorizontalDragGestures(
                    onDragStart = { dragging = true },
                    onDragEnd = {
                        dragging = false
                        currentOnFinished?.invoke()
                    },
                    onDragCancel = { dragging = false },
                    onHorizontalDrag = { change, dragAmount ->
                        change.consume()
                        val usable = (size.width - AppSize.SliderThumbWidth.toPx()).coerceAtLeast(1f)
                        val next = (currentFraction + dragAmount / usable).coerceIn(0f, 1f)
                        currentOnValueChange(valueRange.start + next * span)
                    }
                )
            }
            .pointerInput(valueRange) {
                detectTapGestures(
                    onTap = { offset ->
                        val usable = (size.width - AppSize.SliderThumbWidth.toPx()).coerceAtLeast(1f)
                        val target = ((offset.x - AppSize.SliderThumbWidth.toPx() / 2f) / usable).coerceIn(0f, 1f)
                        currentOnValueChange(valueRange.start + target * span)
                        currentOnFinished?.invoke()
                        haptics.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                    }
                )
            }
    ) {
        Canvas(
            modifier = Modifier
                .fillMaxWidth()
                .height(24.dp)
                .align(Alignment.CenterStart)
        ) {
            val stroke = 6.dp.toPx()
            val centerY = size.height / 2f
            val amplitude = 3.2.dp.toPx()
            val wavelength = 26.dp.toPx()

            drawLine(
                color = track,
                start = Offset(0f, centerY),
                end = Offset(size.width, centerY),
                strokeWidth = stroke,
                cap = StrokeCap.Round
            )

            val endX = size.width * fraction
            if (endX <= stroke) return@Canvas

            val path = Path()
            path.moveTo(0f, centerY)
            var x = 0f
            val step = 3f
            while (x < endX) {
                x = (x + step).coerceAtMost(endX)
                val wave = sin((x / wavelength) * 2f * PI.toFloat()) * amplitude
                path.lineTo(x, centerY + wave)
            }
            path.lineTo(endX, centerY)

            drawPath(
                path = path,
                color = primary,
                style = Stroke(width = stroke, cap = StrokeCap.Round)
            )
        }

        Box(
            modifier = Modifier
                .align(Alignment.CenterStart)
                .offset { IntOffset((travel * fraction).roundToInt(), 0) }
                .size(
                    width = AppSize.SliderThumbWidth,
                    height = AppSize.SliderThumbHeight * thumbScale
                )
                .background(primary, CircleShape)
        )
    }
}
