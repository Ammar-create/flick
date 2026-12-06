package me.ammar.flick.ui

import android.app.Activity
import android.content.Intent
import android.os.Bundle
import android.widget.Toast
import me.ammar.flick.FlickApp
import me.ammar.flick.service.FlickAccessibilityService

/**
 * Invisible trampoline behind every launcher shortcut.
 *
 * A shortcut cannot start a service directly, so it lands here: resolve the action, get out
 * of the way, hand the id to the same dispatcher the gestures and the toolbox use, done.
 * Translucent + noHistory + excludeFromRecents in the manifest, so nothing is left behind
 * in recents and the app underneath stays visible for the screenshot shortcut.
 */
class ShortcutActionActivity : Activity() {

    companion object {
        const val ACTION_RUN_SHORTCUT = "me.ammar.flick.action.RUN_SHORTCUT"
        const val EXTRA_ACTION_ID = "me.ammar.flick.extra.ACTION_ID"

        private const val LEGACY_PREFIX = "me.ammar.flick.action."

        private val LEGACY_ACTIONS = mapOf(
            "TOOLBOX" to "floating-toolbox",
            "SNIP" to "snip-to-clipboard",
            "ASK" to "ask-lastchat",
            "DOWNLOAD" to "abdm-add-download",
            "CLEAN_LINK" to "link-cleaner"
        )
    }

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        overridePendingTransition(0, 0)

        val actionId = resolveActionId(intent)

        // Leave the screen before anything else runs: the underlying app must be the
        // top window again by the time the screenshot shortcut fires the shutter.
        finish()
        overridePendingTransition(0, 0)

        if (actionId.isNullOrBlank()) {
            openApp()
            return
        }

        if (FlickAccessibilityService.instance == null) {
            Toast.makeText(
                applicationContext,
                "Turn on Flick's accessibility service first",
                Toast.LENGTH_SHORT
            ).show()
            openApp()
            return
        }

        FlickApp.instance.actionDispatcher.dispatchDirectAction(actionId)
    }

    private fun resolveActionId(intent: Intent?): String? {
        val explicit = intent?.getStringExtra(EXTRA_ACTION_ID)?.takeIf { it.isNotBlank() }
        if (explicit != null) return explicit

        val action = intent?.action ?: return null
        if (!action.startsWith(LEGACY_PREFIX)) return null
        return LEGACY_ACTIONS[action.removePrefix(LEGACY_PREFIX)]
    }

    private fun openApp() {
        startActivity(
            Intent(this, MainActivity::class.java)
                .addFlags(Intent.FLAG_ACTIVITY_NEW_TASK or Intent.FLAG_ACTIVITY_CLEAR_TOP)
        )
    }
}
