package me.ammar.flick.ui.components

import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.width
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Switch
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.unit.dp
import me.ammar.flick.ui.theme.FlickShapes
import me.ammar.flick.ui.theme.SignalAmber
import me.ammar.flick.ui.theme.SignalGreen

private fun plural(count: Int, noun: String): String =
    if (count == 1) "1 $noun" else "$count ${noun}s"

/**
 * Tucked-corner hero: oversized state headline, tonal container, and the master
 * switch living inside the card instead of in the app bar.
 */
@Composable
fun HeroStatusCard(
    enabled: Boolean,
    accessibilityActive: Boolean,
    zoneCount: Int,
    pluginCount: Int,
    onToggle: (Boolean) -> Unit,
    modifier: Modifier = Modifier
) {
    val container = if (enabled) MaterialTheme.colorScheme.primaryContainer else MaterialTheme.colorScheme.surfaceContainerHigh
    val content = if (enabled) MaterialTheme.colorScheme.onPrimaryContainer else MaterialTheme.colorScheme.onSurface

    Surface(
        modifier = modifier.fillMaxWidth(),
        shape = FlickShapes.Hero,
        color = container,
        contentColor = content
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(start = 24.dp, end = 24.dp, top = 22.dp, bottom = 20.dp)
        ) {
            Row(verticalAlignment = Alignment.CenterVertically) {
                Text(
                    text = "EDGE GESTURE HOST",
                    style = MaterialTheme.typography.labelMediumEmphasized,
                    color = content.copy(alpha = 0.72f),
                    modifier = Modifier.weight(1f)
                )
                StatusPill(
                    label = if (enabled) "Armed" else "Paused",
                    dotColor = if (enabled) SignalGreen else SignalAmber,
                    containerColor = content.copy(alpha = 0.14f),
                    contentColor = content
                )
            }

            Spacer(modifier = Modifier.height(14.dp))

            Text(
                text = if (enabled) "Listening." else "Standing by.",
                style = MaterialTheme.typography.displaySmallEmphasized,
                color = content
            )

            Spacer(modifier = Modifier.height(6.dp))

            Text(
                text = when {
                    !accessibilityActive -> "Accessibility service is off, so nothing is armed yet."
                    enabled -> "${plural(zoneCount, "zone")} armed across ${plural(pluginCount, "extension")}."
                    else -> "${if (zoneCount == 1) "1 zone is" else "$zoneCount zones are"} configured and waiting for the switch."
                },
                style = MaterialTheme.typography.bodyMedium,
                color = content.copy(alpha = 0.78f)
            )

            Spacer(modifier = Modifier.height(18.dp))

            Surface(
                shape = FlickShapes.Small,
                color = content.copy(alpha = 0.10f),
                contentColor = content
            ) {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(start = 16.dp, end = 6.dp, top = 4.dp, bottom = 4.dp)
                        .height(56.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Text(
                        text = "Master switch",
                        style = MaterialTheme.typography.titleMediumEmphasized,
                        color = content,
                        modifier = Modifier.weight(1f)
                    )
                    Switch(checked = enabled, onCheckedChange = onToggle)
                    Spacer(modifier = Modifier.width(6.dp))
                }
            }
        }
    }
}
