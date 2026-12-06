package me.ammar.flick.data

import android.content.Context
import android.content.SharedPreferences
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.serialization.encodeToString
import kotlinx.serialization.json.Json
import me.ammar.flick.model.TriggerModel
import java.io.File

class ServicePreferences(private val context: Context) {
    private val prefs: SharedPreferences = context.getSharedPreferences("flick_prefs", Context.MODE_PRIVATE)
    private val json = Json { ignoreUnknownKeys = true; isLenient = true; prettyPrint = true }

    private val _isServiceEnabled = MutableStateFlow(prefs.getBoolean(KEY_SERVICE_ENABLED, true))
    val isServiceEnabled = _isServiceEnabled.asStateFlow()

    private val _pullDistanceDp = MutableStateFlow(prefs.getInt(KEY_PULL_DISTANCE, 32))
    val pullDistanceDp = _pullDistanceDp.asStateFlow()

    private val _holdDurationMs = MutableStateFlow(prefs.getLong(KEY_HOLD_DURATION, 600L))
    val holdDurationMs = _holdDurationMs.asStateFlow()

    /**
     * Extra wait before the shutter fires, so overlays owned by other apps (launcher panels)
     * can collapse. Defaults to 0: any delay lets the notification shade finish closing,
     * which eats the capture. Users who shoot from a panel app raise it themselves.
     */
    private val _captureDelayMs = MutableStateFlow(0)
    val captureDelayMs = _captureDelayMs.asStateFlow()

    init {
        // Migrate away the 260 ms default: it swallowed every notification-shade snip.
        if (!prefs.getBoolean(KEY_DELAY_DEFAULT_V2, false)) {
            prefs.edit()
                .putInt(KEY_CAPTURE_DELAY_MS, 0)
                .putBoolean(KEY_DELAY_DEFAULT_V2, true)
                .apply()
        }
        _captureDelayMs.value = prefs.getInt(KEY_CAPTURE_DELAY_MS, 0)
    }

    private val _triggers = MutableStateFlow<List<TriggerModel>>(loadTriggersInternal())
    val triggers = _triggers.asStateFlow()

    fun setServiceEnabled(enabled: Boolean) {
        prefs.edit().putBoolean(KEY_SERVICE_ENABLED, enabled).apply()
        _isServiceEnabled.value = enabled
    }

    fun setPullDistanceDp(distance: Int) {
        val clamped = distance.coerceIn(18, 80)
        prefs.edit().putInt(KEY_PULL_DISTANCE, clamped).apply()
        _pullDistanceDp.value = clamped
    }

    fun setHoldDurationMs(duration: Long) {
        val clamped = duration.coerceIn(300L, 2000L)
        prefs.edit().putLong(KEY_HOLD_DURATION, clamped).apply()
        _holdDurationMs.value = clamped
    }

    fun setCaptureDelayMs(delayMs: Int) {
        val clamped = delayMs.coerceIn(0, 1500)
        prefs.edit().putInt(KEY_CAPTURE_DELAY_MS, clamped).apply()
        _captureDelayMs.value = clamped
    }

    fun saveTriggers(triggersList: List<TriggerModel>) {
        try {
            val jsonString = json.encodeToString(triggersList)
            File(context.filesDir, "triggers.json").writeText(jsonString)
            _triggers.value = triggersList
        } catch (t: Throwable) {
            // Silently log
        }
    }

    fun addOrUpdateTrigger(trigger: TriggerModel) {
        val current = _triggers.value.toMutableList()
        val index = current.indexOfFirst { it.id == trigger.id }
        if (index >= 0) {
            current[index] = trigger
        } else {
            current.add(trigger)
        }
        saveTriggers(current)
    }

    fun deleteTrigger(triggerId: String) {
        val current = _triggers.value.toMutableList()
        current.removeAll { it.id == triggerId }
        saveTriggers(current)
    }

    private fun loadTriggersInternal(): List<TriggerModel> {
        val file = File(context.filesDir, "triggers.json")
        var triggersList: List<TriggerModel> = emptyList()
        if (file.exists()) {
            try {
                triggersList = json.decodeFromString<List<TriggerModel>>(file.readText())
            } catch (t: Throwable) {
                // File unreadable or empty, will fall back to assets
            }
        }
        if (triggersList.isEmpty()) {
            triggersList = try {
                context.assets.open("triggers.json").bufferedReader().use {
                    json.decodeFromString<List<TriggerModel>>(it.readText())
                }
            } catch (t: Throwable) {
                defaultFallbackTriggers()
            }
            saveTriggers(triggersList)
        }
        return triggersList
    }

    private fun defaultFallbackTriggers(): List<TriggerModel> = listOf(
        TriggerModel(
            id = "right-swipe",
            edge = "right",
            gesture = "swipe-hold",
            fromPct = 20,
            toPct = 70,
            thicknessPx = 28,
            script = "abdm-add-download",
            comment = "Swipe inward from right edge and hold: open AB DM Add Download"
        ),
        TriggerModel(
            id = "left-swipe",
            edge = "left",
            gesture = "swipe-hold",
            fromPct = 25,
            toPct = 75,
            thicknessPx = 28,
            script = "snip-to-clipboard",
            comment = "Swipe inward from left edge and hold: screen snip to clipboard"
        )
    )

    companion object {
        private const val KEY_SERVICE_ENABLED = "flick_service_enabled"
        private const val KEY_PULL_DISTANCE = "flick_pull_distance"
        private const val KEY_HOLD_DURATION = "flick_hold_duration"
        private const val KEY_CAPTURE_DELAY_MS = "flick_capture_delay_ms"
        private const val KEY_DELAY_DEFAULT_V2 = "flick_capture_delay_default_v2"
    }
}
