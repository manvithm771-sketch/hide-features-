package com.hidefeatures.android

import android.app.Activity
import android.content.ComponentName
import android.content.Intent
import android.os.Bundle
import android.provider.Settings
import android.text.TextUtils
import android.view.Gravity
import android.widget.Button
import android.widget.CheckBox
import android.widget.LinearLayout
import android.widget.TextView
import android.widget.Toast
import com.hidefeatures.android.accessibility.HideFeaturesAccessibilityService

class MainActivity : Activity() {
    private lateinit var status: TextView
    private lateinit var consentCheckBox: CheckBox

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)

        val content = LinearLayout(this).apply {
            orientation = LinearLayout.VERTICAL
            gravity = Gravity.CENTER_HORIZONTAL
            setPadding(32, 40, 32, 32)
            setBackgroundColor(getColor(R.color.screen_background))
        }

        val title = TextView(this).apply {
            text = getString(R.string.app_name)
            setTextColor(getColor(R.color.primary_text))
            textSize = 30f
            gravity = Gravity.CENTER
        }

        status = TextView(this).apply {
            setTextColor(getColor(R.color.secondary_text))
            textSize = 15f
            gravity = Gravity.CENTER
            setPadding(0, 20, 0, 24)
        }

        val disclosureTitle = TextView(this).apply {
            text = "Before enabling recognition"
            setTextColor(getColor(R.color.primary_text))
            textSize = 19f
        }

        val disclosure = TextView(this).apply {
            text = "Android Accessibility can expose visible interface information from the apps you select. Hide Features is configured to observe only Instagram and YouTube. This prototype checks a small set of feature labels and interface structure on this device. It does not save or send screen text, messages, passwords, screenshots or account data. No feature is hidden in this stage."
            setTextColor(getColor(R.color.secondary_text))
            textSize = 14f
            setPadding(0, 12, 0, 12)
        }

        consentCheckBox = CheckBox(this).apply {
            text = "I understand and consent to local interface recognition in Instagram and YouTube."
            setTextColor(getColor(R.color.primary_text))
            textSize = 14f
            isChecked = preferences().getBoolean(PREF_ACCESSIBILITY_CONSENT, false)
        }

        val settingsButton = Button(this).apply {
            text = "Save consent and open Accessibility settings"
            setOnClickListener {
                val accepted = consentCheckBox.isChecked
                preferences().edit()
                    .putBoolean(PREF_ACCESSIBILITY_CONSENT, accepted)
                    .apply()

                if (accepted) {
                    startActivity(Intent(Settings.ACTION_ACCESSIBILITY_SETTINGS))
                } else {
                    Toast.makeText(
                        this@MainActivity,
                        "Consent withdrawn. Recognition will stop processing interface events.",
                        Toast.LENGTH_LONG
                    ).show()
                    refreshStatus()
                }
            }
        }

        val note = TextView(this).apply {
            text = "You can withdraw consent here by unchecking the box and tapping the button. You can also turn the service off at any time in Android Accessibility settings."
            setTextColor(getColor(R.color.secondary_text))
            textSize = 13f
            setPadding(0, 12, 0, 0)
        }

        content.addView(title)
        content.addView(status)
        content.addView(disclosureTitle)
        content.addView(disclosure)
        content.addView(consentCheckBox)
        content.addView(settingsButton)
        content.addView(note)
        setContentView(content)
    }

    override fun onResume() {
        super.onResume()
        refreshStatus()
    }

    private fun refreshStatus() {
        val consent = preferences().getBoolean(PREF_ACCESSIBILITY_CONSENT, false)
        val enabled = isRecognitionServiceEnabled()
        status.text = when {
            !consent -> "Recognition is off. Consent has not been granted."
            enabled -> "Recognition service is enabled. No filtering or overlays are active."
            else -> "Consent saved. Enable Hide Features recognition in Android Accessibility settings."
        }
        if (::consentCheckBox.isInitialized) {
            consentCheckBox.isChecked = consent
        }
    }

    private fun isRecognitionServiceEnabled(): Boolean {
        val enabledServices = Settings.Secure.getString(
            contentResolver,
            Settings.Secure.ENABLED_ACCESSIBILITY_SERVICES
        ) ?: return false
        val expected = ComponentName(this, HideFeaturesAccessibilityService::class.java)
            .flattenToString()
        return TextUtils.SimpleStringSplitter(':').run {
            setString(enabledServices)
            any { it.equals(expected, ignoreCase = true) }
        }
    }

    private fun preferences() = getSharedPreferences(PREFS_NAME, MODE_PRIVATE)

    companion object {
        private const val PREFS_NAME = "hide_features_privacy"
        private const val PREF_ACCESSIBILITY_CONSENT = "accessibility_consent"
    }
}
