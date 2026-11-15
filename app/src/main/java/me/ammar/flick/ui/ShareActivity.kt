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
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import kotlinx.serialization.json.buildJsonObject
import kotlinx.serialization.json.put
import me.ammar.flick.FlickApp
import me.ammar.flick.ui.theme.AppShapes
import me.ammar.flick.ui.theme.AppSpacing
import me.ammar.flick.ui.theme.FlickTheme
import me.ammar.flick.ui.theme.PlumBackground
import me.ammar.flick.ui.theme.PlumOutline
import me.ammar.flick.ui.theme.PlumPrimary
import me.ammar.flick.ui.theme.PlumSurfaceContainer
import me.ammar.flick.ui.theme.PlumTextMuted
import me.ammar.flick.ui.theme.PlumTextPrimary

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
            .background(PlumBackground.copy(alpha = 0.86f))
            .clickable { activity?.finish() },
        contentAlignment = Alignment.Center
    ) {
        Surface(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = AppSpacing.lg)
                .clickable { },
            shape = AppShapes.CardLarge,
            color = PlumSurfaceContainer,
            tonalElevation = 8.dp
        ) {
            Column(modifier = Modifier.padding(AppSpacing.lg)) {
                Text(
                    text = "Flick",
                    style = MaterialTheme.typography.titleLarge,
                    color = PlumTextPrimary,
                    fontWeight = FontWeight.SemiBold
                )
                Spacer(modifier = Modifier.padding(top = AppSpacing.xxs))
                Text(
                    text = url ?: text.take(120),
                    style = MaterialTheme.typography.bodySmall,
                    color = PlumTextMuted,
                    maxLines = 2,
                    overflow = TextOverflow.Ellipsis
                )
                Spacer(modifier = Modifier.padding(top = AppSpacing.md))

                if (plugins.isEmpty()) {
                    Text(
                        text = "No extensions installed. Open Flick and sync the repo.",
                        style = MaterialTheme.typography.bodyMedium,
                        color = PlumTextMuted
                    )
                } else {
                    LazyColumn(
                        modifier = Modifier.heightIn(max = 420.dp),
                        verticalArrangement = Arrangement.spacedBy(AppSpacing.xs)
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
        modifier = Modifier
            .fillMaxWidth()
            .clickable(onClick = onClick),
        shape = AppShapes.CardSmall,
        color = PlumBackground,
        border = androidx.compose.foundation.BorderStroke(width = 1.dp, color = PlumOutline)
    ) {
        Row(
            modifier = Modifier.padding(horizontal = AppSpacing.md, vertical = AppSpacing.sm),
            verticalAlignment = Alignment.CenterVertically
        ) {
            Column(modifier = Modifier.weight(1f)) {
                Text(
                    text = title,
                    style = MaterialTheme.typography.bodyLarge,
                    color = PlumPrimary,
                    fontWeight = FontWeight.Medium
                )
                Text(
                    text = subtitle,
                    style = MaterialTheme.typography.bodySmall,
                    color = PlumTextMuted,
                    maxLines = 2,
                    overflow = TextOverflow.Ellipsis
                )
            }
        }
    }
}
