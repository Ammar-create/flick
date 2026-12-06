package me.ammar.flick.service.screenshot

import android.content.Context
import android.graphics.Bitmap
import android.graphics.Color
import android.graphics.drawable.GradientDrawable
import android.os.CountDownTimer
import android.util.TypedValue
import android.view.Gravity
import android.widget.FrameLayout
import android.widget.ImageView
import android.widget.LinearLayout
import android.widget.TextView

/** What the bar is acting on: the raw capture or the cropped result. */
enum class SnipBarMode { CAPTURED, CROPPED }

/**
 * Floating action bar shown after a capture.
 *
 * CAPTURED: Crop / Lens / Copy, auto-copy after 5 s if untouched.
 * CROPPED:  Save / Lens / Cancel, auto-save after 6 s if untouched. Lens never touches the
 *           clipboard, it hands the bitmap straight to the Google app.
 */
class FloatingSnipBarView(
    private val ctx: Context,
    private val bitmap: Bitmap,
    private val mode: SnipBarMode,
    private val onCropClicked: () -> Unit,
    private val onCopyClicked: () -> Unit,
    private val onLensClicked: () -> Unit,
    private val onCancelClicked: () -> Unit
) : FrameLayout(ctx) {

    private val density = resources.displayMetrics.density
    private var countDownTimer: CountDownTimer? = null

    private val accent = Color.parseColor("#D8B4D8")
    private val lensBlue = Color.parseColor("#3E7FC1")
    private val textPrimary = Color.parseColor("#F5EEF5")
    private val textMuted = Color.parseColor("#A898A6")
    private val surfaceHigh = Color.parseColor("#382C36")
    private val onAccent = Color.parseColor("#3A2338")

    private lateinit var countdownTv: TextView

    init {
        build()
    }

    private fun build() {
        val padH = (16 * density).toInt()
        val padV = (10 * density).toInt()

        val rootCard = LinearLayout(ctx).apply {
            orientation = LinearLayout.HORIZONTAL
            gravity = Gravity.CENTER_VERTICAL
            setPadding(padH, padV, padH, padV)
            background = GradientDrawable().apply {
                setColor(Color.parseColor("#EE1F1820"))
                cornerRadius = 24 * density
                setStroke((1.5f * density).toInt(), Color.parseColor("#4ED8B4D8"))
            }
            elevation = 12 * density
        }

        val thumbView = ImageView(ctx).apply {
            setImageBitmap(bitmap)
            scaleType = ImageView.ScaleType.CENTER_CROP
            layoutParams = LinearLayout.LayoutParams((38 * density).toInt(), (48 * density).toInt()).apply {
                marginEnd = (12 * density).toInt()
            }
            background = GradientDrawable().apply {
                cornerRadius = 8 * density
                setStroke((1 * density).toInt(), accent)
            }
            clipToOutline = true
        }
        rootCard.addView(thumbView)

        val textLayout = LinearLayout(ctx).apply {
            orientation = LinearLayout.VERTICAL
            layoutParams = LinearLayout.LayoutParams(0, LinearLayout.LayoutParams.WRAP_CONTENT, 1f)
        }

        val titleTv = TextView(ctx).apply {
            text = if (mode == SnipBarMode.CROPPED) "Crop ready" else "Screen captured"
            setTextColor(textPrimary)
            setTextSize(TypedValue.COMPLEX_UNIT_SP, 14f)
            paint.isFakeBoldText = true
        }

        countdownTv = TextView(ctx).apply {
            text = if (mode == SnipBarMode.CROPPED) "Auto-saving in 6s..." else "Auto-copying in 5s..."
            setTextColor(textMuted)
            setTextSize(TypedValue.COMPLEX_UNIT_SP, 12f)
        }
        textLayout.addView(titleTv)
        textLayout.addView(countdownTv)
        rootCard.addView(textLayout)

        if (mode == SnipBarMode.CROPPED) {
            rootCard.addView(pill("Save", accent, onAccent, marginEndDp = 6) {
                countDownTimer?.cancel()
                onCopyClicked()
            })
            rootCard.addView(pill("Lens", lensBlue, Color.WHITE, marginEndDp = 6) {
                countDownTimer?.cancel()
                onLensClicked()
            })
            rootCard.addView(pill("Cancel", surfaceHigh, textPrimary, marginEndDp = 0) {
                countDownTimer?.cancel()
                onCancelClicked()
            })
        } else {
            rootCard.addView(pill("Crop", accent, onAccent, marginEndDp = 6) {
                countDownTimer?.cancel()
                onCropClicked()
            })
            rootCard.addView(pill("Lens", lensBlue, Color.WHITE, marginEndDp = 6) {
                countDownTimer?.cancel()
                onLensClicked()
            })
            rootCard.addView(pill("Copy", surfaceHigh, textPrimary, marginEndDp = 0) {
                countDownTimer?.cancel()
                onCopyClicked()
            })
        }

        val lp = LayoutParams(
            LayoutParams.WRAP_CONTENT,
            LayoutParams.WRAP_CONTENT
        ).apply {
            gravity = Gravity.BOTTOM or Gravity.CENTER_HORIZONTAL
            bottomMargin = (48 * density).toInt()
        }
        addView(rootCard, lp)

        val durationMs = if (mode == SnipBarMode.CROPPED) 6000L else 5000L
        countDownTimer = object : CountDownTimer(durationMs, 1000) {
            override fun onTick(millisUntilFinished: Long) {
                val seconds = (millisUntilFinished / 1000) + 1
                countdownTv.text = if (mode == SnipBarMode.CROPPED) {
                    "Auto-saving in ${seconds}s..."
                } else {
                    "Auto-copying in ${seconds}s..."
                }
            }

            override fun onFinish() {
                onCopyClicked()
            }
        }.start()
    }

    private fun pill(
        label: String,
        bgColor: Int,
        fgColor: Int,
        marginEndDp: Int,
        onClick: () -> Unit
    ): TextView = TextView(ctx).apply {
        text = label
        setTextColor(fgColor)
        setTextSize(TypedValue.COMPLEX_UNIT_SP, 13f)
        paint.isFakeBoldText = true
        val btnPadH = (12 * density).toInt()
        val btnPadV = (8 * density).toInt()
        setPadding(btnPadH, btnPadV, btnPadH, btnPadV)
        background = GradientDrawable().apply {
            setColor(bgColor)
            cornerRadius = 100 * density
        }
        layoutParams = LinearLayout.LayoutParams(
            LinearLayout.LayoutParams.WRAP_CONTENT,
            LinearLayout.LayoutParams.WRAP_CONTENT
        ).apply {
            marginEnd = (marginEndDp * density).toInt()
        }
        setOnClickListener { onClick() }
    }

    fun cancelTimer() {
        countDownTimer?.cancel()
    }
}
