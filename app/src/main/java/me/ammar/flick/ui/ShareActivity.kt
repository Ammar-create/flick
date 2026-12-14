package me.ammar.flick.ui

import android.app.Activity
import android.content.Intent
import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.Extension
import androidx.compose.material3.MaterialShapes
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import kotlinx.serialization.json.buildJsonObject
import kotlinx.serialization.json.put
import me.ammar.flick.FlickApp
import me.ammar.flick.ui.components.SquircleIconBadge
import me.ammar.flick.ui.theme.FlickShapes
import me.ammar.flick.ui.theme.FlickTheme
import me.ammar.flick.ui.theme.RelaySpacing
import me.ammar.flick.ui.theme.WordmarkStyle

/**
 * Entry point for the Android share sheet and the text selection menu.
 *
 * Receives whatever was shared, lets the user pick an extension, and runs it with the
 * payload already in args: { text, url }. Extensions read args.url instead of the
 * clipboard, which is what makes share-sheet flows reliable.
 */
class ShareActivity : ComponentActivity() {

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)

        val shared = sharedText(intent)
        if (shared.isNullOrBlank()) {
            finish()
            return
        }

        setContent {
            FlickTheme {
                ShareMenu(text = shared)
            }
        }
    }

    private fun sharedText(intent: Intent?): String? {
        if (intent == null) return null
        return when (intent.action) {
            Intent.ACTION_PROCESS_TEXT ->
                intent.getCharSequenceExtra(Intent.EXTRA_PROCESS_TEXT)?.toString()

            else -> intent.getStringExtra(Intent.EXTRA_TEXT)
        }
    }
}

@Composable
private fun ShareMenu(text: String) {
    val context = LocalContext.current
    val activity = context as? Activity
    val plugins by FlickApp.instance.repoSyncManager.installedPlugins.collectAsStateWithLifecycle()
    val url = remember(text) { Regex("https?://\\S+").find(text)?.value }

    Box(
        modifier = Modifier
            .fillMaxSize()
            .background(MaterialTheme.colorScheme.scrim.copy(alpha = 0.62f))
            .clickable { activity?.finish() },
        contentAlignment = Alignment.Center
    ) {
        Surface(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = RelaySpacing.l)
                .clickable { },
            shape = FlickShapes.Hero,
            color = MaterialTheme.colorScheme.surfaceContainerLow,
            contentColor = MaterialTheme.colorScheme.onSurface,
            shadowElevation = 16.dp
        ) {
            Column(modifier = Modifier.padding(RelaySpacing.xl)) {
                Text(
                    text = "Flick",
                    style = WordmarkStyle,
                    color = MaterialTheme.colorScheme.onSurface
                )
                Spacer(modifier = Modifier.height(4.dp))
                Text(
                    text = url ?: text.take(140),
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                    maxLines = 2,
                    overflow = TextOverflow.Ellipsis
                )

                Spacer(modifier = Modifier.height(RelaySpacing.l))

                if (plugins.isEmpty()) {
                    Text(
                        text = "No extensions installed. Open Flick and sync the repository first.",
                        style = MaterialTheme.typography.bodyMedium,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                } else {
                    LazyColumn(
                        modifier = Modifier.heightIn(max = 420.dp),
                        verticalArrangement = Arrangement.spacedBy(4.dp)
                    ) {
                        items(plugins, key = { it.id }) { plugin ->
                            ShareActionRow(
                                title = plugin.name,
                                subtitle = plugin.description ?: plugin.id,
                                onClick = {
                                    val args = buildJsonObject {
                                        put("text", text)
                                        url?.let { put("url", it) }
                                    }
                                    FlickApp.instance.actionDispatcher
                                        .dispatchDirectAction(plugin.id, args)
                                    activity?.finish()
                                }
                            )
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun ShareActionRow(
    title: String,
    subtitle: String,
    onClick: () -> Unit
) {
    Surface(
        onClick = onClick,
        modifier = Modifier.fillMaxWidth(),
        shape = FlickShapes.Small,
        color = MaterialTheme.colorScheme.surfaceContainerHigh,
        contentColor = MaterialTheme.colorScheme.onSurface
    ) {
        Row(
            modifier = Modifier.padding(horizontal = 14.dp, vertical = 12.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            SquircleIconBadge(
                imageVector = Icons.Outlined.Extension,
                contentDescription = null,
                size = 40.dp,
                containerColor = MaterialTheme.colorScheme.secondaryContainer,
                contentColor = MaterialTheme.colorScheme.onSecondaryContainer,
                polygon = MaterialShapes.Clover8Leaf
            )
            Spacer(modifier = Modifier.width(12.dp))
            Column(modifier = Modifier.weight(1f)) {
                Text(
                    text = title,
                    style = MaterialTheme.typography.titleSmallEmphasized,
                    maxLines = 1
                )
                Text(
                    text = subtitle,
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                    maxLines = 2,
                    overflow = TextOverflow.Ellipsis
                )
            }
        }
    }
}
