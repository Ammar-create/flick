package me.ammar.flick.shortcuts

import android.content.Context
import android.content.Intent
import android.util.Log
import androidx.core.content.pm.ShortcutInfoCompat
import androidx.core.content.pm.ShortcutManagerCompat
import androidx.core.graphics.drawable.IconCompat
import me.ammar.flick.FlickApp
import me.ammar.flick.ui.ShortcutActionActivity

/**
 * Publishes every Flick action as an Android dynamic shortcut, so the system shortcut
 * pickers (long-press menu, slice/panel pickers, automation apps) can list them.
 *
 * Shortcuts are fully dynamic on purpose: the plugin list is data, and the dev flavour
 * ships with a different applicationId, which a hardcoded shortcuts.xml targetPackage
 * would break. Everything here resolves the intent against the running package instead.
 */
object ShortcutPublisher {
    private const val TAG = "ShortcutPublisher"
    private const val PREFS = "flick_shortcuts"
    private const val KEY_SIGNATURE = "published_signature"
    private const val CATEGORY_ID = "me.ammar.flick.category.QUICK_ACTION"

    /** Republish in the background. Cheap when nothing changed: a string compare. */
    @JvmStatic
    fun refresh(force: Boolean = false) {
        val thread = Thread {
            try {
                publish(FlickApp.instance, force)
            } catch (t: Throwable) {
                Log.w(TAG, "Shortcut publish failed", t)
            }
        }
        thread.name = "flick-shortcuts"
        thread.isDaemon = true
        thread.start()
    }

    /** Returns how many shortcuts were published by this call (0 when nothing changed). */
    @Synchronized
    fun publish(context: Context, force: Boolean = false): Int {
        val actions = FlickActionCatalog.all(context.repoSyncPlugins())
        if (actions.isEmpty()) return 0

        val signature = actions.joinToString("|") { "${it.id}:${it.title}" }
        val prefs = context.getSharedPreferences(PREFS, Context.MODE_PRIVATE)
        if (!force && prefs.getString(KEY_SIGNATURE, null) == signature) {
            return 0
        }

        // Several OEM launchers cap dynamic shortcuts well below the action count.
        // Rank puts the core five first so a small cap still leaves the useful ones.
        val max = ShortcutManagerCompat.getMaxShortcutCountPerActivity(context)
            .let { if (it <= 0) 5 else it }
        val publishable = actions.take(max)
        val shortcutInfos = publishable.mapIndexed { index, action -> buildShortcut(context, action, index) }

        val applied = ShortcutManagerCompat.setDynamicShortcuts(context, shortcutInfos)
        if (!applied) {
            // Rate limited (background update) or rejected: do NOT record the signature,
            // so the next foreground refresh publishes again instead of staying empty.
            Log.w(TAG, "Shortcut publish rejected (rate limited?)")
            return 0
        }

        prefs.edit().putString(KEY_SIGNATURE, signature).apply()
        Log.i(TAG, "Published ${shortcutInfos.size} shortcuts (cap $max, ${actions.size} actions)")
        return shortcutInfos.size
    }

    private fun Context.repoSyncPlugins() =
        (applicationContext as? FlickApp)?.repoSyncManager?.installedPlugins?.value
            ?: (applicationContext as? FlickApp)?.repoSyncManager?.manifest?.value?.plugins
            ?: emptyList()

    private fun buildShortcut(context: Context, action: FlickAction, rank: Int): ShortcutInfoCompat {
        val launchIntent = Intent(context, ShortcutActionActivity::class.java).apply {
            this.action = ShortcutActionActivity.ACTION_RUN_SHORTCUT
            putExtra(ShortcutActionActivity.EXTRA_ACTION_ID, action.id)
            addFlags(Intent.FLAG_ACTIVITY_NEW_TASK or Intent.FLAG_ACTIVITY_CLEAR_TOP)
        }

        val longLabel = "${action.title} - ${action.summary}".take(60)

        return ShortcutInfoCompat.Builder(context, action.id)
            .setShortLabel(action.title)
            .setLongLabel(longLabel)
            .setIcon(IconCompat.createWithResource(context, action.iconRes))
            .setIntent(launchIntent)
            .setRank(rank)
            .setCategories(setOf(CATEGORY_ID))
            .build()
    }
}
