package com.smitg.translateapp.overlay

import android.annotation.SuppressLint
import android.content.Context
import android.graphics.Color
import android.graphics.Typeface
import android.graphics.drawable.GradientDrawable
import android.os.Build
import android.util.TypedValue
import android.view.Gravity
import android.view.MotionEvent
import android.widget.EditText
import android.widget.FrameLayout
import android.widget.LinearLayout
import android.widget.TextView
import com.smitg.translateapp.a11y.ScreenTextAccessibilityService
import com.smitg.translateapp.prefs.AppPrefs
import com.smitg.translateapp.translate.TranslateClient
import java.util.concurrent.Executors
import kotlin.math.abs

/**
 * Floating bubble + translation panel built from framework widgets only.
 * Inflating Material XML from a Service context is a common phone crash
 * ([android.view.InflateException]).
 */
@SuppressLint("ClickableViewAccessibility")
class ScreenTranslateOverlay(
    context: Context,
    private val onDrag: (dx: Int, dy: Int) -> Unit,
    private val onExpandedChanged: (Boolean) -> Unit = {}
) : FrameLayout(context) {

    private val bubble: TextView
    private val panel: LinearLayout
    private val sourceText: EditText
    private val resultText: TextView
    private val statusText: TextView
    private val translateButton: TextView
    private val io = Executors.newSingleThreadExecutor()

    private var downX = 0f
    private var downY = 0f
    private var dragging = false

    init {
        val d = context.resources.displayMetrics.density

        bubble = TextView(context).apply {
            layoutParams = LayoutParams(dp(56), dp(56))
            background = oval(0xFF1B6BFF.toInt())
            gravity = Gravity.CENTER
            text = "Aあ"
            setTextColor(Color.WHITE)
            typeface = Typeface.DEFAULT_BOLD
            textSize = 16f
        }

        val title = TextView(context).apply {
            layoutParams = LinearLayout.LayoutParams(0, LayoutParams.WRAP_CONTENT, 1f)
            text = "Translate"
            setTextColor(0xFF101828.toInt())
            typeface = Typeface.DEFAULT_BOLD
        }
        val collapse = TextView(context).apply {
            layoutParams = LinearLayout.LayoutParams(dp(36), dp(36))
            gravity = Gravity.CENTER
            text = "✕"
            setTextColor(0xFF101828.toInt())
            textSize = 16f
            setOnClickListener { collapse() }
        }
        val header = LinearLayout(context).apply {
            orientation = LinearLayout.HORIZONTAL
            gravity = Gravity.CENTER_VERTICAL
            addView(title)
            addView(collapse)
        }

        sourceText = EditText(context).apply {
            layoutParams = LinearLayout.LayoutParams(
                LayoutParams.MATCH_PARENT,
                LayoutParams.WRAP_CONTENT
            ).also { it.topMargin = dp(4) }
            hint = "On-screen or pasted text"
            setHintTextColor(0xFF98A2B3.toInt())
            setTextColor(0xFF101828.toInt())
            setTextSize(TypedValue.COMPLEX_UNIT_SP, 14f)
            minLines = 3
            maxLines = 5
            gravity = Gravity.TOP
            if (Build.VERSION.SDK_INT >= 29) {
                isForceDarkAllowed = false
            }
        }

        translateButton = TextView(context).apply {
            layoutParams = LinearLayout.LayoutParams(
                LayoutParams.MATCH_PARENT,
                dp(44)
            ).also { it.topMargin = dp(8) }
            background = roundRect(0xFF1B6BFF.toInt(), d * 8)
            gravity = Gravity.CENTER
            text = "Translate"
            setTextColor(Color.WHITE)
            typeface = Typeface.DEFAULT_BOLD
            setOnClickListener { translateNow() }
        }

        resultText = TextView(context).apply {
            layoutParams = LinearLayout.LayoutParams(
                LayoutParams.MATCH_PARENT,
                LayoutParams.WRAP_CONTENT
            ).also { it.topMargin = dp(8) }
            setTextColor(0xFF101828.toInt())
            setTextSize(TypedValue.COMPLEX_UNIT_SP, 14f)
            setTextIsSelectable(true)
        }

        statusText = TextView(context).apply {
            layoutParams = LinearLayout.LayoutParams(
                LayoutParams.MATCH_PARENT,
                LayoutParams.WRAP_CONTENT
            ).also { it.topMargin = dp(4) }
            setTextColor(0xFF667085.toInt())
            setTextSize(TypedValue.COMPLEX_UNIT_SP, 12f)
        }

        panel = LinearLayout(context).apply {
            orientation = LinearLayout.VERTICAL
            layoutParams = LayoutParams(dp(280), LayoutParams.WRAP_CONTENT)
            background = roundRect(0xFFF7FAFF.toInt(), d * 16, 0xFFD0D8E8.toInt())
            setPadding(dp(12), dp(12), dp(12), dp(12))
            visibility = GONE
            addView(header)
            addView(sourceText)
            addView(translateButton)
            addView(resultText)
            addView(statusText)
        }

        addView(panel)
        addView(bubble)
        bubble.setOnTouchListener { _, event -> handleBubbleTouch(event) }
    }

    private fun handleBubbleTouch(event: MotionEvent): Boolean {
        when (event.actionMasked) {
            MotionEvent.ACTION_DOWN -> {
                downX = event.rawX
                downY = event.rawY
                dragging = false
                return true
            }
            MotionEvent.ACTION_MOVE -> {
                val dx = (event.rawX - downX).toInt()
                val dy = (event.rawY - downY).toInt()
                if (abs(dx) > 8 || abs(dy) > 8) {
                    dragging = true
                    onDrag(dx, dy)
                    downX = event.rawX
                    downY = event.rawY
                }
                return true
            }
            MotionEvent.ACTION_UP, MotionEvent.ACTION_CANCEL -> {
                if (!dragging) expand()
                return true
            }
        }
        return false
    }

    private fun expand() {
        try {
            panel.visibility = VISIBLE
            bubble.visibility = GONE
            onExpandedChanged(true)
            val captured = ScreenTextAccessibilityService.currentScreenText()
            if (captured.isNotBlank() && sourceText.text.isNullOrBlank()) {
                sourceText.setText(captured)
                statusText.text = "Captured from the current screen"
            } else if (captured.isBlank()) {
                statusText.text = "Paste text, or enable screen-text access in the app."
            }
        } catch (t: Throwable) {
            statusText.text = "Could not read the screen: ${t.message}"
        }
    }

    private fun collapse() {
        panel.visibility = GONE
        bubble.visibility = VISIBLE
        onExpandedChanged(false)
    }

    private fun translateNow() {
        val prefs = AppPrefs(context)
        val text = sourceText.text?.toString().orEmpty()
        translateButton.isEnabled = false
        statusText.text = "Translating…"
        try {
            io.execute {
                val result = runCatching {
                    TranslateClient.translate(text, prefs.sourceLang, prefs.targetLang)
                }
                post {
                    translateButton.isEnabled = true
                    result.onSuccess {
                        resultText.text = it.translatedText
                        statusText.text = "via ${it.provider}"
                    }.onFailure {
                        resultText.text = ""
                        statusText.text = it.message ?: "Translation failed"
                    }
                }
            }
        } catch (t: Throwable) {
            translateButton.isEnabled = true
            statusText.text = t.message ?: "Could not start translation"
        }
    }

    override fun onDetachedFromWindow() {
        super.onDetachedFromWindow()
        io.shutdownNow()
    }

    private fun dp(value: Int): Int =
        (value * resources.displayMetrics.density).toInt()

    private fun oval(color: Int) = GradientDrawable().apply {
        shape = GradientDrawable.OVAL
        setColor(color)
    }

    private fun roundRect(fill: Int, radius: Float, stroke: Int? = null) =
        GradientDrawable().apply {
            shape = GradientDrawable.RECTANGLE
            setColor(fill)
            cornerRadius = radius
            if (stroke != null) {
                setStroke(dp(1).coerceAtLeast(1), stroke)
            }
        }
}
