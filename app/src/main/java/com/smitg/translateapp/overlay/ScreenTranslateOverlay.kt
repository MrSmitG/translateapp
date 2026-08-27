package com.smitg.translateapp.overlay

import android.annotation.SuppressLint
import android.content.Context
import android.view.LayoutInflater
import android.view.MotionEvent
import android.view.View
import android.widget.Button
import android.widget.EditText
import android.widget.FrameLayout
import android.widget.LinearLayout
import android.widget.TextView
import com.smitg.translateapp.R
import com.smitg.translateapp.a11y.ScreenTextAccessibilityService
import com.smitg.translateapp.prefs.AppPrefs
import com.smitg.translateapp.translate.TranslateClient
import java.util.concurrent.Executors
import kotlin.math.abs

/**
 * Floating bubble + translation panel. All user callbacks are wrapped so a
 * translation or accessibility failure cannot take down the process.
 */
@SuppressLint("ClickableViewAccessibility")
class ScreenTranslateOverlay(
    context: Context,
    private val onDrag: (dx: Int, dy: Int) -> Unit
) : FrameLayout(context) {

    private val bubble: TextView
    private val panel: LinearLayout
    private val sourceText: EditText
    private val resultText: TextView
    private val statusText: TextView
    private val translateButton: Button
    private val io = Executors.newSingleThreadExecutor()

    private var downX = 0f
    private var downY = 0f
    private var dragging = false

    init {
        LayoutInflater.from(context).inflate(R.layout.overlay_bubble, this, true)
        bubble = findViewById(R.id.bubble)
        panel = findViewById(R.id.panel)
        sourceText = findViewById(R.id.sourceText)
        resultText = findViewById(R.id.resultText)
        statusText = findViewById(R.id.statusText)
        translateButton = findViewById(R.id.translateButton)

        findViewById<View>(R.id.collapseButton).setOnClickListener {
            collapse()
        }
        translateButton.setOnClickListener { translateNow() }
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
                if (!dragging) {
                    expand()
                }
                return true
            }
        }
        return false
    }

    private fun expand() {
        try {
            panel.visibility = View.VISIBLE
            bubble.visibility = View.GONE
            val captured = ScreenTextAccessibilityService.currentScreenText()
            if (captured.isNotBlank() && sourceText.text.isNullOrBlank()) {
                sourceText.setText(captured)
                statusText.text = "Captured from the current screen"
            } else if (captured.isBlank()) {
                statusText.text = "Accessibility is off — paste text, or enable screen-text access in the app."
            }
        } catch (t: Throwable) {
            statusText.text = "Could not read the screen: ${t.message}"
        }
    }

    private fun collapse() {
        panel.visibility = View.GONE
        bubble.visibility = View.VISIBLE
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
}
