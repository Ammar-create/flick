package me.ammar.flick.shortcuts

import me.ammar.flick.R
import me.ammar.flick.model.PluginEntry

/**
 * One executable Flick action, in the exact shape the launcher shortcut sheet needs.
 *
 * The core list is deliberately the same four actions the floating toolbox exposes, plus
 * the toolbox itself, so a shortcut can never point at something the in-app menu does not
 * have. Plugin-provided actions are appended after the core ones.
 */
data class FlickAction(
    val id: String,
    val title: String,
    val summary: String,
    val iconRes: Int
)

object FlickActionCatalog {

    private val core: List<FlickAction> = listOf(
        FlickAction(
            id = "floating-toolbox",
            title = "Flick Toolbox",
            summary = "Open the floating action menu",
            iconRes = R.drawable.ic_shortcut_toolbox
        ),
        FlickAction(
            id = "snip-to-clipboard",
            title = "Snip Screen",
            summary = "Crop the screen straight to the clipboard",
            iconRes = R.drawable.ic_shortcut_snip
        ),
        FlickAction(
            id = "ask-lastchat",
            title = "Ask LastChat",
            summary = "Send selected or clipboard text to the assistant",
            iconRes = R.drawable.ic_shortcut_ask
        ),
        FlickAction(
            id = "abdm-add-download",
            title = "Add Download",
            summary = "Open AB Download Manager with the clipboard URL",
            iconRes = R.drawable.ic_shortcut_download
        ),
        FlickAction(
            id = "link-cleaner",
            title = "Clean Link",
            summary = "Strip trackers and copy the clean URL",
            iconRes = R.drawable.ic_shortcut_link
        )
    )

    fun core(): List<FlickAction> = core

    fun pluginActions(plugins: List<PluginEntry>): List<FlickAction> = plugins
        .filter { plugin -> core.none { it.id == plugin.id } }
        .map { plugin ->
            FlickAction(
                id = plugin.id,
                title = plugin.name,
                summary = plugin.description?.takeIf { it.isNotBlank() } ?: "Flick extension action",
                iconRes = R.drawable.ic_shortcut_plugin
            )
        }

    fun all(plugins: List<PluginEntry>): List<FlickAction> = core + pluginActions(plugins)
}
