package com.smitg.translateapp

import android.Manifest
import android.content.Intent
import android.net.Uri
import android.os.Build
import android.os.Bundle
import android.provider.Settings
import android.view.View
import android.widget.ArrayAdapter
import android.widget.Toast
import androidx.activity.result.contract.ActivityResultContracts
import androidx.appcompat.app.AppCompatActivity
import androidx.core.app.NotificationManagerCompat
import com.smitg.translateapp.crash.CrashReporter
import com.smitg.translateapp.databinding.ActivityMainBinding
import com.smitg.translateapp.overlay.OverlayAttachGuard
import com.smitg.translateapp.overlay.OverlayService
import com.smitg.translateapp.prefs.AppPrefs

class MainActivity : AppCompatActivity() {

    private lateinit var binding: ActivityMainBinding
    private lateinit var prefs: AppPrefs

    private val notificationPermission = registerForActivityResult(
        ActivityResultContracts.RequestPermission()
    ) { if (::binding.isInitialized) refreshStatus() }

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        try {
            binding = ActivityMainBinding.inflate(layoutInflater)
            setContentView(binding.root)
        } catch (t: Throwable) {
            CrashReporter.record(this, t)
            val fallback = android.widget.TextView(this).apply {
                text = "UI failed to load. Reinstall the APK.\n\n${android.util.Log.getStackTraceString(t)}"
                setPadding(48, 48, 48, 48)
                setTextIsSelectable(true)
            }
            setContentView(fallback)
            return
        }
        prefs = AppPrefs(this)

        setupLanguages()
        showCrashIfPresent()

        binding.overlayPermissionButton.setOnClickListener { openOverlaySettings() }
        binding.notificationPermissionButton.setOnClickListener { requestNotifications() }
        binding.a11yPermissionButton.setOnClickListener { openAccessibilitySettings() }
        binding.toggleOverlayButton.setOnClickListener { toggleOverlay() }
        binding.clearCrashButton.setOnClickListener {
            CrashReporter.clear(this)
            binding.crashCard.visibility = View.GONE
        }
    }

    override fun onResume() {
        super.onResume()
        if (!::binding.isInitialized) return
        refreshStatus()
        showCrashIfPresent()
    }

    private fun setupLanguages() {
        val labels = AppPrefs.LANGUAGES.map { it.second }
        val adapter = ArrayAdapter(this, android.R.layout.simple_spinner_dropdown_item, labels)
        binding.sourceLang.adapter = adapter
        binding.targetLang.adapter = adapter
        binding.sourceLang.setSelection(indexOfLang(prefs.sourceLang))
        binding.targetLang.setSelection(indexOfLang(prefs.targetLang))
        binding.sourceLang.setOnItemSelectedListener(SimpleSelection {
            prefs.sourceLang = AppPrefs.LANGUAGES[it].first
        })
        binding.targetLang.setOnItemSelectedListener(SimpleSelection {
            prefs.targetLang = AppPrefs.LANGUAGES[it].first
        })
    }

    private fun indexOfLang(code: String): Int {
        val index = AppPrefs.LANGUAGES.indexOfFirst { it.first == code }
        return if (index >= 0) index else 0
    }

    private fun refreshStatus() {
        val overlayOk = OverlayAttachGuard.canAttach(this)
        binding.overlayStatus.text = if (overlayOk) {
            "Overlay: granted"
        } else {
            "Overlay: missing — starting without this crashes the app"
        }
        val notificationsOk = NotificationManagerCompat.from(this).areNotificationsEnabled()
        binding.notificationStatus.text = if (notificationsOk) {
            "Notifications: granted"
        } else {
            "Notifications: missing (needed for the overlay foreground service)"
        }
        val a11yOk = isAccessibilityEnabled()
        binding.a11yStatus.text = if (a11yOk) {
            "Screen text: enabled"
        } else {
            "Screen text: off (overlay still works; paste text to translate)"
        }
        binding.toggleOverlayButton.text = if (OverlayService.running) {
            getString(R.string.stop_overlay)
        } else {
            getString(R.string.start_overlay)
        }
    }

    private fun toggleOverlay() {
        if (OverlayService.running) {
            OverlayAttachGuard.stop(this)
            binding.toggleOverlayButton.postDelayed({ refreshStatus() }, 300)
            return
        }
        if (!OverlayAttachGuard.canAttach(this)) {
            Toast.makeText(this, "Grant “Display over other apps” first.", Toast.LENGTH_LONG).show()
            openOverlaySettings()
            return
        }
        val started = OverlayAttachGuard.startSafely(this)
        if (!started) {
            Toast.makeText(this, "Could not start overlay — permission missing.", Toast.LENGTH_LONG).show()
        }
        binding.toggleOverlayButton.postDelayed({ refreshStatus() }, 400)
        showCrashIfPresent()
    }

    private fun openOverlaySettings() {
        val intent = Intent(
            Settings.ACTION_MANAGE_OVERLAY_PERMISSION,
            Uri.parse("package:$packageName")
        )
        startActivity(intent)
    }

    private fun openAccessibilitySettings() {
        startActivity(Intent(Settings.ACTION_ACCESSIBILITY_SETTINGS))
    }

    private fun requestNotifications() {
        if (Build.VERSION.SDK_INT >= 33) {
            notificationPermission.launch(Manifest.permission.POST_NOTIFICATIONS)
        } else {
            startActivity(Intent(Settings.ACTION_APP_NOTIFICATION_SETTINGS).apply {
                putExtra(Settings.EXTRA_APP_PACKAGE, packageName)
            })
        }
    }

    private fun isAccessibilityEnabled(): Boolean {
        val enabled = Settings.Secure.getString(
            contentResolver,
            Settings.Secure.ENABLED_ACCESSIBILITY_SERVICES
        ) ?: return false
        return enabled.contains(packageName, ignoreCase = true)
    }

    private fun showCrashIfPresent() {
        val crash = CrashReporter.read(this) ?: return
        binding.crashCard.visibility = View.VISIBLE
        binding.crashLog.text = crash
    }

    private class SimpleSelection(private val onSelect: (Int) -> Unit) :
        android.widget.AdapterView.OnItemSelectedListener {
        override fun onItemSelected(
            parent: android.widget.AdapterView<*>?,
            view: View?,
            position: Int,
            id: Long
        ) {
            onSelect(position)
        }

        override fun onNothingSelected(parent: android.widget.AdapterView<*>?) = Unit
    }
}
