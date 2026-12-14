package me.ammar.flick.ui.components

import androidx.compose.animation.core.animateDpAsState
import androidx.compose.animation.core.spring
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.interaction.collectIsPressedAsState
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.defaultMinSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.width
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialShapes
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.unit.dp
import androidx.graphics.shapes.RoundedPolygon
import me.ammar.flick.ui.theme.AppSize
import me.ammar.flick.ui.theme.SmoothRoundedShape

/**
 * Action tile. Corner radius softens outward on press (32 -> 42dp) while the
 * whole surface squishes to 0.97, so the tap is felt before the screen changes.
 */
@Composable
fun ActionTile(
    title: String,
    subtitle: String,
    imageVector: ImageVector,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
    containerColor: Color = MaterialTheme.colorScheme.surfaceContainerHigh,
    contentColor: Color = MaterialTheme.colorScheme.onSurface,
    badgeColor: Color = MaterialTheme.colorScheme.secondaryContainer,
    badgeContentColor: Color = MaterialTheme.colorScheme.onSecondaryContainer,
    polygon: RoundedPolygon = MaterialShapes.Cookie9Sided,
    horizontal: Boolean = false
) {
    val interactionSource = remember { MutableInteractionSource() }
    val pressed by interactionSource.collectIsPressedAsState()
    val radius by animateDpAsState(
        targetValue = if (pressed) 42.dp else 32.dp,
        animationSpec = spring(dampingRatio = 0.6f, stiffness = 800f),
        label = "tileRadius"
    )
    val shape = remember(radius) { SmoothRoundedShape(radius) }

    Surface(
        onClick = onClick,
        modifier = modifier
            .fillMaxWidth()
            .pressScale(interactionSource, 0.97f),
        shape = shape,
        color = containerColor,
        contentColor = contentColor,
        interactionSource = interactionSource
    ) {
        if (horizontal) {
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .defaultMinSize(minHeight = 72.dp)
                    .padding(horizontal = 16.dp, vertical = 12.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                SquircleIconBadge(
                    imageVector = imageVector,
                    contentDescription = null,
                    containerColor = badgeColor,
                    contentColor = badgeContentColor,
                    polygon = polygon
                )
                Spacer(modifier = Modifier.width(14.dp))
                Column(modifier = Modifier.weight(1f)) {
                    Text(text = title, style = MaterialTheme.typography.titleMediumEmphasized)
                    Text(
                        text = subtitle,
                        style = MaterialTheme.typography.bodySmall,
                        color = contentColor.copy(alpha = 0.72f)
                    )
                }
            }
        } else {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .defaultMinSize(minHeight = 132.dp)
                    .padding(16.dp),
                verticalArrangement = Arrangement.Top
            ) {
                SquircleIconBadge(
                    imageVector = imageVector,
                    contentDescription = null,
                    containerColor = badgeColor,
                    contentColor = badgeContentColor,
                    polygon = polygon
                )
                Spacer(modifier = Modifier.height(14.dp))
                Text(text = title, style = MaterialTheme.typography.titleMediumEmphasized)
                Spacer(modifier = Modifier.height(2.dp))
                Text(
                    text = subtitle,
                    style = MaterialTheme.typography.bodySmall,
                    color = contentColor.copy(alpha = 0.72f)
                )
            }
        }
    }
}

/** Fixed-height spacer used between stacked tiles. */
@Composable
fun TileGap() {
    Spacer(modifier = Modifier.height(AppSize.BadgeSmall / 3))
}
