package com.kiefner.c_tune_clock

import android.content.Intent
import android.os.Bundle
import android.view.View
import android.widget.Button
import androidx.activity.result.contract.ActivityResultContracts
import androidx.appcompat.app.AppCompatActivity
import androidx.core.content.ContextCompat
import com.kiefner.c_tune_clock.service.ListenerForegroundService

class MainActivity : AppCompatActivity() {
    private var isRecording = false
    private lateinit var toggleButton: Button

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)

        // Check if onboarding is complete
        val preferences = getSharedPreferences("prefs", MODE_PRIVATE)
        val onboardingComplete = preferences.getBoolean("onboarding_complete", false)

        if (!onboardingComplete) {
            // Launch OnboardingActivity
            val intent = Intent(this, OnboardingActivity::class.java)
            startActivity(intent)
            finish()
            return
        }

        setContentView(R.layout.activity_main)
        hideSystemUI()

        toggleButton = findViewById(R.id.btn_toggle_recording)
        updateButtonText()
        val recordPermissionRequest = registerForActivityResult(ActivityResultContracts.RequestPermission()) { granted ->
            if (granted) {
                // user granted RECORD_AUDIO
                val startIntent = Intent(this, ListenerForegroundService::class.java).apply {
                    action = ListenerForegroundService.ACTION_START
                }
                ContextCompat.startForegroundService(this, startIntent)
                isRecording = true
                updateButtonText()
            } else {
                // permission denied; revert toggle state
                isRecording = false
                updateButtonText()
            }
        }

        toggleButton.setOnClickListener {
            if (!isRecording) {
                // Check permission and request if needed
                val hasPerm = checkSelfPermission(android.Manifest.permission.RECORD_AUDIO) == android.content.pm.PackageManager.PERMISSION_GRANTED
                if (hasPerm) {
                    val startIntent = Intent(this, ListenerForegroundService::class.java).apply {
                        action = ListenerForegroundService.ACTION_START
                    }
                    ContextCompat.startForegroundService(this, startIntent)
                    isRecording = true
                    updateButtonText()
                } else {
                    // Request permission; on grant the registered callback will start the service
                    recordPermissionRequest.launch(android.Manifest.permission.RECORD_AUDIO)
                }
            } else {
                val stopIntent = Intent(this, ListenerForegroundService::class.java).apply {
                    action = ListenerForegroundService.ACTION_STOP
                }
                startService(stopIntent)
                isRecording = false
                updateButtonText()
            }
        }
    }

    private fun updateButtonText() {
        if (::toggleButton.isInitialized) {
            toggleButton.text = if (isRecording) "Stop Recording" else "Start Recording"
        }
    }

    override fun onWindowFocusChanged(hasFocus: Boolean) {
        super.onWindowFocusChanged(hasFocus)
        if (hasFocus) {
            hideSystemUI()
        }
    }

    private fun hideSystemUI() {
        window.decorView.systemUiVisibility = (
            // Enables immersive sticky mode.
            View.SYSTEM_UI_FLAG_IMMERSIVE_STICKY or
                // Makes the content appear under the system bars.
                View.SYSTEM_UI_FLAG_LAYOUT_STABLE or
                View.SYSTEM_UI_FLAG_LAYOUT_HIDE_NAVIGATION or
                View.SYSTEM_UI_FLAG_LAYOUT_FULLSCREEN or
                // Hides the navigation bar and status bar.
                View.SYSTEM_UI_FLAG_HIDE_NAVIGATION or
                View.SYSTEM_UI_FLAG_FULLSCREEN
        )
    }

    override fun onBackPressed() {
        // Set onboarding_complete to false
        val preferences = getSharedPreferences("prefs", MODE_PRIVATE)
        preferences.edit().putBoolean("onboarding_complete", false).apply()

        // Navigate back to OnboardingActivity
        val intent = Intent(this, OnboardingActivity::class.java)
        startActivity(intent)
        finish()
    }
}
