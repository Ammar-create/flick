package me.ammar.flick.ui.theme

import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Shapes
import androidx.compose.runtime.Immutable
import androidx.compose.ui.geometry.Rect
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Outline
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.Shape
import androidx.compose.ui.unit.Density
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.LayoutDirection
import androidx.compose.ui.unit.dp
import androidx.graphics.shapes.CornerRounding
import androidx.graphics.shapes.RoundedPolygon
import androidx.graphics.shapes.rectangle
import kotlin.math.min

/** Relay spacing scale. Section gaps do the separating; dividers are not used. */
object RelaySpacing {
    val xxs = 4.dp
    val xs = 8.dp
    val s = 12.dp
    val m = 16.dp
    val l = 20.dp
    val xl = 24.dp
    val xxl = 32.dp
    val section = 40.dp
    val touchTarget = 48.dp
}

/** Shared component sizes for chrome, badges, dock and floating action button. */
object AppSize {
    val Badge = 44.dp
    val BadgeLarge = 56.dp
    val BadgeSmall = 36.dp
    val Icon = 22.dp
    val IconSmall = 18.dp
    val DockHeight = 64.dp
    val DockItem = 52.dp
    val Fab = 60.dp
    val SliderThumbWidth = 6.dp
    val SliderThumbHeight = 26.dp
    val ListRow = 64.dp
}

/**
 * Continuous-curvature squircle. `RoundedPolygon.rectangle` with smoothing = 0.6f
 * removes the curvature kink a plain RoundedCornerShape shows at radii >= 24dp.
 */
@Immutable
class SmoothRoundedShape(
    private val topStart: Dp,
    private val topEnd: Dp,
    private val bottomEnd: Dp,
    private val bottomStart: Dp,
    private val smoothing: Float = 0.6f
) : Shape {
    constructor(all: Dp, smoothing: Float = 0.6f) : this(all, all, all, all, smoothing)

    override fun createOutline(size: Size, layoutDirection: LayoutDirection, density: Density): Outline {
        if (size.width <= 0f || size.height <= 0f) {
            return Outline.Rectangle(Rect(0f, 0f, size.width, size.height))
        }
        val maxRadius = min(size.width, size.height) / 2f
        fun rounding(corner: Dp): CornerRounding = with(density) {
            CornerRounding(corner.toPx().coerceAtMost(maxRadius), smoothing)
        }
        val (tl, tr) = if (layoutDirection == LayoutDirection.Ltr) topStart to topEnd else topEnd to topStart
        val (bl, br) = if (layoutDirection == LayoutDirection.Ltr) bottomStart to bottomEnd else bottomEnd to bottomStart
        // Vertex order of RoundedPolygon.rectangle: bottom-right, bottom-left, top-left, top-right.
        val polygon = RoundedPolygon.rectangle(
            width = size.width,
            height = size.height,
            perVertexRounding = listOf(rounding(br), rounding(bl), rounding(tl), rounding(tr)),
            centerX = size.width / 2f,
            centerY = size.height / 2f
        )
        return Outline.Generic(polygon.toComposePath())
    }

    override fun equals(other: Any?): Boolean {
        if (this === other) return true
        if (other !is SmoothRoundedShape) return false
        return topStart == other.topStart && topEnd == other.topEnd &&
            bottomEnd == other.bottomEnd && bottomStart == other.bottomStart &&
            smoothing == other.smoothing
    }

    override fun hashCode(): Int {
        var result = topStart.hashCode()
        result = 31 * result + topEnd.hashCode()
        result = 31 * result + bottomEnd.hashCode()
        result = 31 * result + bottomStart.hashCode()
        result = 31 * result + smoothing.hashCode()
        return result
    }
}

/** Converts a graphics-shapes polygon into a Compose path, one cubic segment at a time. */
fun RoundedPolygon.toComposePath(): Path {
    val path = Path()
    val segments = cubics
    for (i in segments.indices) {
        val c = segments[i]
        if (i == 0) path.moveTo(c.anchor0X, c.anchor0Y)
        path.cubicTo(c.control0X, c.control0Y, c.control1X, c.control1Y, c.anchor1X, c.anchor1Y)
    }
    path.close()
    return path
}

/** Flick shape hierarchy: tucked-corner heroes, squircle cards, pill chrome. */
object FlickShapes {
    val Hero = SmoothRoundedShape(44.dp, 44.dp, 44.dp, 18.dp)
    val HeroPressed = SmoothRoundedShape(54.dp, 54.dp, 54.dp, 30.dp)
    val Device = SmoothRoundedShape(32.dp)
    val DevicePressed = SmoothRoundedShape(44.dp)
    val Dialog = SmoothRoundedShape(36.dp)
    val SheetTop = SmoothRoundedShape(topStart = 36.dp, topEnd = 36.dp, bottomEnd = 0.dp, bottomStart = 0.dp)
    val Small = SmoothRoundedShape(20.dp)
    val Pill = RoundedCornerShape(percent = 50)
    val ExtraSmall = RoundedCornerShape(10.dp)

    // Grouped list geometry: 26dp outer corners, 6dp inner seam.
    private val GroupOuter = 26.dp
    private val GroupInner = 6.dp

    fun group(position: GroupPosition): Shape = when (position) {
        GroupPosition.Single -> SmoothRoundedShape(GroupOuter)
        GroupPosition.First -> SmoothRoundedShape(topStart = GroupOuter, topEnd = GroupOuter, bottomEnd = GroupInner, bottomStart = GroupInner)
        GroupPosition.Middle -> SmoothRoundedShape(GroupInner)
        GroupPosition.Last -> SmoothRoundedShape(topStart = GroupInner, topEnd = GroupInner, bottomEnd = GroupOuter, bottomStart = GroupOuter)
    }
}

enum class GroupPosition { Single, First, Middle, Last }

// MaterialExpressiveTheme only accepts CornerBasedShape slots, so the theme-level
// shape fallbacks stay rounded rectangles. Components opt into FlickShapes
// (continuous-curvature squircles) directly.
val FlickMaterialShapes = Shapes(
    extraSmall = RoundedCornerShape(10.dp),
    small = RoundedCornerShape(20.dp),
    medium = RoundedCornerShape(32.dp),
    large = RoundedCornerShape(36.dp),
    extraLarge = RoundedCornerShape(44.dp)
)
