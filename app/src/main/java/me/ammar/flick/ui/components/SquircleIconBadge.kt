package me.ammar.flick.ui.components

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.size
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialShapes
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.material3.toShape
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.unit.Dp
import androidx.graphics.shapes.RoundedPolygon
import me.ammar.flick.ui.theme.AppSize

/**
 * Organic polygon badge. Each entity category gets its own MaterialShapes
 * silhouette so an item is recognisable before its label is read.
 */
@Composable
fun SquircleIconBadge(
    imageVector: ImageVector,
    contentDescription: String?,
    modifier: Modifier = Modifier,
    size: Dp = AppSize.Badge,
    iconSize: Dp = AppSize.Icon,
    containerColor: Color = MaterialTheme.colorScheme.surfaceContainerHighest,
    contentColor: Color = MaterialTheme.colorScheme.onSurface,
    polygon: RoundedPolygon = MaterialShapes.Cookie9Sided
) {
    val shape = polygon.toShape()
    Box(
        modifier = modifier
            .size(size)
            .background(color = containerColor, shape = shape),
        contentAlignment = Alignment.Center
    ) {
        Icon(
            imageVector = imageVector,
            contentDescription = contentDescription,
            modifier = Modifier.size(iconSize),
            tint = contentColor
        )
    }
}

/** Text variant of the polygon badge, used for counts and short glyph labels. */
@Composable
fun PolygonTextBadge(
    text: String,
    modifier: Modifier = Modifier,
    size: Dp = AppSize.Badge,
    containerColor: Color = MaterialTheme.colorScheme.surfaceContainerHighest,
    contentColor: Color = MaterialTheme.colorScheme.onSurface,
    polygon: RoundedPolygon = MaterialShapes.Cookie6Sided
) {
    val shape = polygon.toShape()
    Box(
        modifier = modifier
            .size(size)
            .background(color = containerColor, shape = shape),
        contentAlignment = Alignment.Center
    ) {
        Text(
            text = text,
            style = MaterialTheme.typography.titleSmallEmphasized,
            color = contentColor
        )
    }
}
