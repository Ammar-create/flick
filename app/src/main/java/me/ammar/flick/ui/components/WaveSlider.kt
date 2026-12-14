package me.ammar.flick.ui.components

import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.spring
import androidx.compose.foundation.background
import androidx.compose.foundation.gestures.detectHorizontalDragGestures
import androidx.compose.foundation.gestures.detectTapGestures
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.material3.LinearWavyProgressIndicator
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
import kotlin.math.roundToInt

/**
 * Wave slider: a LinearWavyProgressIndicator track with a pill thumb. The wave
 * flattens to 0.25 amplitude while scrubbing and springs back on release, and
 * the thumb stretches from a dot into a bar while held.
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
    val amplitude by animateFloatAsState(
        targetValue = if (dragging) 0.25f else 1f,
        animationSpec = spring(dampingRatio = 1f, stiffness = 800f),
        label = "waveAmplitude"
    )
    val thumbScale by animateFloatAsState(
        targetValue = if (dragging) 1.15f else 1f,
        animationSpec = spring(dampingRatio = 0.6f, stiffness = 700f),
        label = "thumbScale"
    )
    val strokePx = with(density) { 6.dp.toPx() }

    Box(
        modifier = modifier
            .fillMaxWidth()
            .height(52.dp)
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
        LinearWavyProgressIndicator(
            progress = { fraction },
            modifier = Modifier
                .fillMaxWidth()
                .align(Alignment.CenterStart),
            color = MaterialTheme.colorScheme.primary,
            trackColor = MaterialTheme.colorScheme.surfaceContainerHighest,
            stroke = Stroke(width = strokePx, cap = StrokeCap.Round),
            trackStroke = Stroke(width = strokePx, cap = StrokeCap.Round),
            amplitude = { amplitude },
            wavelength = 28.dp
        )

        Box(
            modifier = Modifier
                .align(Alignment.CenterStart)
                .offset { IntOffset((travel * fraction).roundToInt(), 0) }
                .size(
                    width = AppSize.SliderThumbWidth,
                    height = AppSize.SliderThumbHeight * thumbScale
                )
                .background(MaterialTheme.colorScheme.primary, CircleShape)
        )
    }
}
