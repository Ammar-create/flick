package me.ammar.flick.service.overlay

import android.accessibilityservice.AccessibilityService
import android.content.Context
import android.graphics.PixelFormat
import android.graphics.drawable.GradientDrawable
import android.os.Handler
import android.os.Looper
import android.os.SystemClock
import android.util.Log
import android.util.TypedValue
import android.view.Gravity
import android.view.View
import android.view.WindowManager
import android.widget.FrameLayout
import android.widget.LinearLayout
import android.widget.TextView
import androidx.compose.material3.MaterialShapes
import kotlinx.serialization.Serializable
import kotlinx.serialization.json.Json

@Serializable
data class OverlayMenuItem(
    val id: String,
    val title: String,
    val subtitle: String? = null,
    val action: String? = null
)

@Serializable
data class OverlayMenuConfig(
    val title: String,
    val subtitle: String? = null,
    val items: List<OverlayMenuItem> = emptyList()
)

/**
 * Floating toolbox window. View-based on purpose: it is hosted by the
 * accessibility service, outside any composition, so it carries the Ember tokens
 * from [OverlayPalette] instead of MaterialTheme.
 */
class FloatingOnScreenOverlayView(
    context: Context,
    private val config: OverlayMenuConfig,
    private val onItemClicked: (OverlayMenuItem) -> Unit,
    private val onDismiss: () -> Unit
) : FrameLayout(context) {

    private val density = resources.displayMetrics.density
    private val shownAt = SystemClock.uptimeMillis()

    private val badgePolygons = listOf(
        MaterialShapes.Cookie9Sided,
        MaterialShapes.Clover4Leaf,
        MaterialShapes.Pentagon,
        MaterialShapes.Gem,
        MaterialShapes.Cookie12Sided,
        MaterialShapes.Arch
    )

    init {
        // Scrim: tapping outside dismisses. Taps during the first 400 ms are
        // ignored, because the finger that fired the gesture is still down.
        setBackgroundColor(OverlayPalette.Scrim)
        setOnClickListener {
            if (SystemClock.uptimeMillis() - shownAt > 400L) onDismiss()
        }

        val cardWidth = (320 * density).toInt()
        val card = LinearLayout(context).apply {
            orientation = LinearLayout.VERTICAL
            val pad = (20 * density).toInt()
            setPadding(pad, pad, pad, pad)
            background = roundedBackground(28f, OverlayPalette.Surface, density)
            elevation = 20 * density
            setOnClickListener { /* consume taps inside the card */ }
        }

        // Header
        val headerRow = LinearLayout(context).apply {
            orientation = LinearLayout.HORIZONTAL
            gravity = Gravity.CENTER_VERTICAL
            layoutParams = LinearLayout.LayoutParams(
                LinearLayout.LayoutParams.MATCH_PARENT,
                LinearLayout.LayoutParams.WRAP_CONTENT
            ).apply { bottomMargin = (16 * density).toInt() }
        }

        val titleCol = LinearLayout(context).apply {
            orientation = LinearLayout.VERTICAL
            layoutParams = LinearLayout.LayoutParams(0, LinearLayout.LayoutParams.WRAP_CONTENT, 1f)
        }

        titleCol.addView(TextView(context).apply {
            text = config.title
            setTextColor(OverlayPalette.OnSurface)
            setTextSize(TypedValue.COMPLEX_UNIT_SP, 18f)
            paint.isFakeBoldText = true
        })

        if (!config.subtitle.isNullOrBlank()) {
            titleCol.addView(TextView(context).apply {
                text = config.subtitle
                setTextColor(OverlayPalette.OnSurfaceVariant)
                setTextSize(TypedValue.COMPLEX_UNIT_SP, 12f)
                setPadding(0, (3 * density).toInt(), 0, 0)
            })
        }
        headerRow.addView(titleCol)

        val closeBtn = TextView(context).apply {
            text = "X"
            setTextColor(OverlayPalette.OnSurfaceVariant)
            setTextSize(TypedValue.COMPLEX_UNIT_SP, 14f)
            paint.isFakeBoldText = true
            gravity = Gravity.CENTER
            val btnSize = (34 * density).toInt()
            layoutParams = LinearLayout.LayoutParams(btnSize, btnSize)
            background = roundedBackground(17f, OverlayPalette.SurfaceHighest, density)
            setOnClickListener { onDismiss() }
        }
        headerRow.addView(closeBtn)
        card.addView(headerRow)

        // Items
        config.items.forEachIndexed { index, item ->
            val row = LinearLayout(context).apply {
                orientation = LinearLayout.HORIZONTAL
                gravity = Gravity.CENTER_VERTICAL
                val itemPadH = (14 * density).toInt()
                val itemPadV = (12 * density).toInt()
                setPadding(itemPadH, itemPadV, itemPadH, itemPadV)
                background = withRipple(roundedBackground(18f, OverlayPalette.SurfaceHigh, density))
                isClickable = true
                isFocusable = true
                layoutParams = LinearLayout.LayoutParams(
                    LinearLayout.LayoutParams.MATCH_PARENT,
                    LinearLayout.LayoutParams.WRAP_CONTENT
                ).apply { bottomMargin = (8 * density).toInt() }
                setOnClickListener { onItemClicked(item) }
            }

            // Letter badge inside an organic polygon silhouette.
            val badge = FrameLayout(context).apply {
                val size = (38 * density).toInt()
                layoutParams = LinearLayout.LayoutParams(size, size).apply {
                    marginEnd = (12 * density).toInt()
                }
                background = PolygonDrawable(badgePolygons[index % badgePolygons.size], OverlayPalette.PrimaryContainer)
                addView(TextView(context).apply {
                    text = item.title.take(1).uppercase()
                    setTextColor(OverlayPalette.OnPrimaryContainer)
                    setTextSize(TypedValue.COMPLEX_UNIT_SP, 14f)
                    paint.isFakeBoldText = true
                    gravity = Gravity.CENTER
                    layoutParams = FrameLayout.LayoutParams(
                        FrameLayout.LayoutParams.MATCH_PARENT,
                        FrameLayout.LayoutParams.MATCH_PARENT
                    )
                })
            }
            row.addView(badge)

            val textCol = LinearLayout(context).apply {
                orientation = LinearLayout.VERTICAL
                layoutParams = LinearLayout.LayoutParams(0, LinearLayout.LayoutParams.WRAP_CONTENT, 1f)
            }
            textCol.addView(TextView(context).apply {
                text = item.title
                setTextColor(OverlayPalette.OnSurface)
                setTextSize(TypedValue.COMPLEX_UNIT_SP, 15f)
                paint.isFakeBoldText = true
            })
            if (!item.subtitle.isNullOrBlank()) {
                textCol.addView(TextView(context).apply {
                    text = item.subtitle
                    setTextColor(OverlayPalette.OnSurfaceVariant)
                    setTextSize(TypedValue.COMPLEX_UNIT_SP, 12f)
                    setPadding(0, (2 * density).toInt(), 0, 0)
                })
            }
            row.addView(textCol)

            card.addView(row)
        }

        val cardLp = LayoutParams(cardWidth, LayoutParams.WRAP_CONTENT).apply {
            gravity = Gravity.CENTER
        }
        addView(card, cardLp)
    }
}

object FloatingOnScreenOverlayManager {
    private const val TAG = "FloatingOverlayMgr"
    private val mainHandler = Handler(Looper.getMainLooper())
    private var activeOverlayView: FloatingOnScreenOverlayView? = null
    private var activeWindowManager: WindowManager? = null

    @Volatile
    private var lastDetachAt = 0L

    fun show(
        service: AccessibilityService,
        config: OverlayMenuConfig,
        onItemClicked: (OverlayMenuItem) -> Unit
    ) {
        mainHandler.post {
            // Detach synchronously. Calling the public dismiss() here would post a
            // second runnable that lands AFTER addView and removes the fresh view,
            // which is exactly why the toolbar used to flash and disappear.
            detachActive()

            val windowManager = service.getSystemService(Context.WINDOW_SERVICE) as WindowManager
            val overlay = FloatingOnScreenOverlayView(
                context = service,
                config = config,
                onItemClicked = { item ->
                    // Detach synchronously, before the action runs. Posting the removal
                    // (as dismiss() does) lets a screenshot fire while the card is still
                    // attached, which is exactly how the toolbox ended up in captures.
                    detachActive()
                    onItemClicked(item)
                },
                onDismiss = {
                    dismiss(service)
                }
            )

            val params = WindowManager.LayoutParams().apply {
                type = WindowManager.LayoutParams.TYPE_ACCESSIBILITY_OVERLAY
                flags = WindowManager.LayoutParams.FLAG_LAYOUT_IN_SCREEN or
                        WindowManager.LayoutParams.FLAG_LAYOUT_NO_LIMITS
                format = PixelFormat.TRANSLUCENT
                width = WindowManager.LayoutParams.MATCH_PARENT
                height = WindowManager.LayoutParams.MATCH_PARENT
                gravity = Gravity.CENTER
            }

            try {
                windowManager.addView(overlay, params)
                activeOverlayView = overlay
                activeWindowManager = windowManager
                Log.i(TAG, "Showing on-screen overlay: ${config.title}")
            } catch (t: Throwable) {
                Log.e(TAG, "Failed to show on-screen overlay", t)
            }
        }
    }

    fun dismiss(service: Context) {
        mainHandler.post { detachActive() }
    }

    /**
     * Removes the overlay right now and reports whether a window was actually attached.
     * Main thread only. Used by the screenshot pipeline, which cannot wait for a posted
     * dismissal without risking the card being captured.
     */
    fun detachNow(): Boolean {
        if (activeOverlayView == null) return false
        detachActive()
        return true
    }

    /**
     * Milliseconds since the last overlay window was removed. The screenshot pipeline uses
     * this instead of a blind delay: an overlay dismissed a moment ago still needs the
     * compositor to catch up, while a gesture-triggered capture with no overlay waits zero.
     */
    fun millisSinceLastDetach(): Long {
        val at = lastDetachAt
        if (at == 0L) return Long.MAX_VALUE
        return SystemClock.uptimeMillis() - at
    }

    private fun detachActive() {
        val view = activeOverlayView ?: return
        val windowManager = activeWindowManager
        activeOverlayView = null
        activeWindowManager = null
        lastDetachAt = SystemClock.uptimeMillis()
        try {
            windowManager?.removeView(view)
            Log.i(TAG, "Dismissed on-screen overlay")
        } catch (t: Throwable) {
            // View already detached, nothing to do
        }
    }
}
