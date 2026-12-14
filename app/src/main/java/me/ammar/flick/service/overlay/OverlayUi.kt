package me.ammar.flick.service.overlay

import android.content.res.ColorStateList
import android.graphics.Canvas
import android.graphics.Color
import android.graphics.ColorFilter
import android.graphics.Matrix
import android.graphics.Paint
import android.graphics.Path
import android.graphics.PixelFormat
import android.graphics.Rect
import android.graphics.RectF
import android.graphics.drawable.Drawable
import android.graphics.drawable.GradientDrawable
import android.graphics.drawable.RippleDrawable
import androidx.graphics.shapes.RoundedPolygon

/**
 * Ember palette for the View-based overlays: the floating toolbox, the snip bar
 * and the crop surface. These windows are drawn outside the Compose tree, so
 * they carry their own copy of the theme tokens.
 */
object OverlayPalette {
    val Scrim = Color.parseColor("#8C000000")
    val SurfaceLowest = Color.parseColor("#FF140C09")
    val Surface = Color.parseColor("#FF271E19")
    val SurfaceHigh = Color.parseColor("#FF322823")
    val SurfaceHighest = Color.parseColor("#FF3D332E")
    val Primary = Color.parseColor("#FFFFB692")
    val OnPrimary = Color.parseColor("#FF562000")
    val PrimaryContainer = Color.parseColor("#FF793000")
    val OnPrimaryContainer = Color.parseColor("#FFFFDBCB")
    val PrimaryLow = Color.parseColor("#44FFB692")
    val Tertiary = Color.parseColor("#FF73D5E2")
    val OnTertiary = Color.parseColor("#FF00363C")
    val ErrorContainer = Color.parseColor("#FF93000A")
    val OnErrorContainer = Color.parseColor("#FFFFDAD6")
    val OnSurface = Color.parseColor("#FFF0DFD8")
    val OnSurfaceVariant = Color.parseColor("#FFDBC1B6")
    val OutlineVariant = Color.parseColor("#FF55433A")
    val Ripple = Color.parseColor("#33FFB692")
}

/** Continuous-corner rounded rectangle, as close as GradientDrawable gets. */
fun roundedBackground(
    cornerDp: Float,
    fill: Int,
    density: Float,
    strokeDp: Float = 0f,
    strokeColor: Int = Color.TRANSPARENT
): GradientDrawable = GradientDrawable().apply {
    shape = GradientDrawable.RECTANGLE
    setColor(fill)
    cornerRadius = cornerDp * density
    if (strokeDp > 0f) {
        setStroke((strokeDp * density).toInt().coerceAtLeast(1), strokeColor)
    }
}

fun withRipple(content: GradientDrawable, rippleColor: Int = OverlayPalette.Ripple): RippleDrawable =
    RippleDrawable(ColorStateList.valueOf(rippleColor), content, null)

/**
 * Draws a Material 3 Expressive polygon (Cookie9, Clover8, Pentagon and friends)
 * fitted to the drawable bounds. Used for the overlay icon badges.
 */
class PolygonDrawable(
    private val polygon: RoundedPolygon,
    private val fill: Int,
    private val rotationDeg: Float = 0f
) : Drawable() {

    private val paint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
        color = fill
        style = Paint.Style.FILL
    }
    private var cachedPath: Path? = null

    override fun onBoundsChange(bounds: Rect) {
        cachedPath = buildPath(bounds)
    }

    override fun draw(canvas: Canvas) {
        val path = cachedPath ?: buildPath(bounds).also { cachedPath = it }
        canvas.drawPath(path, paint)
    }

    private fun buildPath(bounds: Rect): Path {
        val path = Path()
        val cubics = polygon.cubics
        for (index in cubics.indices) {
            val cubic = cubics[index]
            if (index == 0) path.moveTo(cubic.anchor0X, cubic.anchor0Y)
            path.cubicTo(
                cubic.control0X, cubic.control0Y,
                cubic.control1X, cubic.control1Y,
                cubic.anchor1X, cubic.anchor1Y
            )
        }
        path.close()

        val box = RectF()
        path.computeBounds(box, true)
        val sourceWidth = box.width().coerceAtLeast(0.001f)
        val sourceHeight = box.height().coerceAtLeast(0.001f)
        val scaleX = bounds.width() / sourceWidth
        val scaleY = bounds.height() / sourceHeight

        val matrix = Matrix()
        matrix.setScale(scaleX, scaleY)
        matrix.postTranslate(bounds.left - box.left * scaleX, bounds.top - box.top * scaleY)
        if (rotationDeg != 0f) {
            matrix.postRotate(rotationDeg, bounds.exactCenterX(), bounds.exactCenterY())
        }
        path.transform(matrix)
        return path
    }

    override fun setAlpha(alpha: Int) {
        paint.alpha = alpha
    }

    override fun setColorFilter(colorFilter: ColorFilter?) {
        paint.colorFilter = colorFilter
    }

    @Deprecated("Deprecated in Java")
    override fun getOpacity(): Int = PixelFormat.TRANSLUCENT
}
