package me.ammar.flick.ui.theme

import androidx.compose.material3.Typography
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.sp
import java.util.Locale

// Languages whose shaping breaks under negative tracking. Track is zeroed for them.
private val UntrackedLanguages = setOf(
    "ar", "fa", "ur", "he", "hi", "mr", "ne", "bn", "pa", "gu",
    "ta", "te", "kn", "ml", "si", "th", "lo", "km", "my", "ja", "ko", "zh"
)

private fun style(size: Int, line: Int, weight: Int, trackingEm: Float, tracked: Boolean): TextStyle =
    TextStyle(
        fontFamily = FontFamily.SansSerif,
        fontWeight = FontWeight(weight),
        fontSize = size.sp,
        lineHeight = line.sp,
        letterSpacing = if (tracked) (size * trackingEm).sp else 0.sp
    )

/**
 * Full Material 3 Expressive type scale (30 slots): every base style plus its
 * Emphasized counterpart. Weights are the variable-font targets from the M3E
 * table, so system Roboto renders them directly on Android 12+.
 */
fun flickTypography(language: String = Locale.getDefault().language): Typography {
    val tracked = language.lowercase() !in UntrackedLanguages
    fun base(size: Int, line: Int, weight: Int, track: Float) = style(size, line, weight, track, tracked)
    fun emph(size: Int, line: Int, weight: Int, track: Float) = style(size, line, weight, track, tracked)

    return Typography(
        displayLarge = base(76, 80, 450, -0.030f),
        displayMedium = base(58, 62, 450, -0.025f),
        displaySmall = base(44, 50, 500, -0.020f),
        headlineLarge = base(36, 42, 500, -0.015f),
        headlineMedium = base(30, 36, 500, -0.010f),
        headlineSmall = base(24, 30, 520, -0.005f),
        titleLarge = base(22, 28, 520, 0f),
        titleMedium = base(17, 24, 540, 0.005f),
        titleSmall = base(14, 20, 600, 0.008f),
        bodyLarge = base(16, 24, 400, 0.010f),
        bodyMedium = base(14, 20, 400, 0.015f),
        bodySmall = base(12, 16, 420, 0.025f),
        labelLarge = base(15, 20, 600, 0.010f),
        labelMedium = base(13, 16, 600, 0.030f),
        labelSmall = base(11, 16, 640, 0.045f),
        displayLargeEmphasized = emph(76, 80, 700, -0.035f),
        displayMediumEmphasized = emph(58, 62, 680, -0.030f),
        displaySmallEmphasized = emph(44, 50, 680, -0.025f),
        headlineLargeEmphasized = emph(36, 42, 680, -0.020f),
        headlineMediumEmphasized = emph(30, 36, 660, -0.015f),
        headlineSmallEmphasized = emph(24, 30, 650, -0.010f),
        titleLargeEmphasized = emph(22, 28, 650, 0f),
        titleMediumEmphasized = emph(17, 24, 680, 0.005f),
        titleSmallEmphasized = emph(14, 20, 700, 0.008f),
        bodyLargeEmphasized = emph(16, 24, 560, 0.010f),
        bodyMediumEmphasized = emph(14, 20, 560, 0.015f),
        bodySmallEmphasized = emph(12, 16, 580, 0.025f),
        labelLargeEmphasized = emph(15, 20, 720, 0.010f),
        labelMediumEmphasized = emph(13, 16, 720, 0.030f),
        labelSmallEmphasized = emph(11, 16, 720, 0.045f)
    )
}

// Wordmark slot: 28sp / 760 / -0.04em.
val WordmarkStyle = TextStyle(
    fontFamily = FontFamily.SansSerif,
    fontWeight = FontWeight(760),
    fontSize = 28.sp,
    lineHeight = 32.sp,
    letterSpacing = (-1.12).sp
)
