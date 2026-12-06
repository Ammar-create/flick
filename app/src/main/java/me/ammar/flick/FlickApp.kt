package me.ammar.flick

import android.app.Application
import me.ammar.flick.data.ServicePreferences
import me.ammar.flick.engine.ActionDispatcher
import me.ammar.flick.engine.RepoSyncManager
import me.ammar.flick.engine.ShizukuBridge
import me.ammar.flick.service.FlickAccessibilityService
import me.ammar.flick.shortcuts.ShortcutPublisher

class FlickApp : Application() {

    companion object {
        lateinit var instance: FlickApp
            private set
    }

    lateinit var servicePreferences: ServicePreferences
        private set

    lateinit var repoSyncManager: RepoSyncManager
        private set

    lateinit var actionDispatcher: ActionDispatcher
        private set

    override fun onCreate() {
        super.onCreate()
        instance = this

        servicePreferences = ServicePreferences(this)
        ShizukuBridge.init()
        repoSyncManager = RepoSyncManager(this)
        actionDispatcher = ActionDispatcher(this, servicePreferences, repoSyncManager) {
            FlickAccessibilityService.instance
        }

        // Register every action with the system shortcut manager on cold start.
        // Signature-guarded inside, so this is a string compare on later launches.
        ShortcutPublisher.refresh()
    }
}
