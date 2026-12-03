package com.hidefeatures.android

import android.app.Activity
import android.content.ClipData
import android.content.ClipboardManager
import android.content.ComponentName
import android.content.Intent
import android.os.Bundle
import android.provider.Settings
import android.text.TextUtils
import android.view.Gravity
import android.widget.*
import com.hidefeatures.android.accessibility.HideFeaturesAccessibilityService

class MainActivity : Activity() {
    private lateinit var status: TextView
    private lateinit var consent: CheckBox
    private lateinit var suppression: CheckBox
    private lateinit var contentSuppression: CheckBox
    private lateinit var diagnostics: TextView
    private lateinit var structureDiagnostics: TextView
    private lateinit var contentDiagnostics: TextView

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        val root = LinearLayout(this).apply {
            orientation = LinearLayout.VERTICAL
            gravity = Gravity.CENTER_HORIZONTAL
            setPadding(32, 40, 32, 32)
            setBackgroundColor(getColor(R.color.screen_background))
        }

        root.addView(TextView(this).apply {
            text = getString(R.string.app_name)
            setTextColor(getColor(R.color.primary_text))
            textSize = 30f
            gravity = Gravity.CENTER
        })
        status = TextView(this).apply {
            setTextColor(getColor(R.color.secondary_text))
            textSize = 15f
            gravity = Gravity.CENTER
            setPadding(0, 20, 0, 24)
        }
        root.addView(status)
        root.addView(TextView(this).apply {
            text = "Recognition observes only Instagram and YouTube. Visible labels are classified locally; screen text, messages, passwords and screenshots are not saved or sent."
            setTextColor(getColor(R.color.secondary_text))
            textSize = 14f
        })

        consent = CheckBox(this).apply {
            text = "I consent to local interface recognition in Instagram and YouTube."
            isChecked = prefs().getBoolean(CONSENT, false)
        }
        root.addView(consent)
        root.addView(Button(this).apply {
            text = "Save recognition consent / Accessibility settings"
            setOnClickListener {
                val accepted = consent.isChecked
                prefs().edit().putBoolean(CONSENT, accepted).apply()
                if (accepted) {
                    startActivity(Intent(Settings.ACTION_ACCESSIBILITY_SETTINGS))
                } else {
                    prefs().edit().putBoolean(SUPPRESSION, false).apply()
                    suppression.isChecked = false
                    prefs().edit().putBoolean(CONTENT_SUPPRESSION, false).apply()
                    contentSuppression.isChecked = false
                    Toast.makeText(
                        this@MainActivity,
                        "Recognition and suppression disabled.",
                        Toast.LENGTH_LONG
                    ).show()
                    refresh()
                }
            }
        })

        suppression = CheckBox(this).apply {
            text = "Enable navigation suppression and selected-destination guard (Instagram Reels, Instagram Explore and YouTube Shorts)."
            isChecked = prefs().getBoolean(SUPPRESSION, false)
            setPadding(0, 18, 0, 8)
        }
        root.addView(suppression)
        contentSuppression = CheckBox(this).apply {
            text = "Enable detected Reel / Shorts feed and player suppression (experimental)"
            isChecked = prefs().getBoolean(CONTENT_SUPPRESSION, false)
            setPadding(0, 8, 0, 8)
        }
        root.addView(contentSuppression)
        root.addView(Button(this).apply {
            text = "Apply suppression setting"
            setOnClickListener {
                if ((suppression.isChecked || contentSuppression.isChecked) &&
                    !prefs().getBoolean(CONSENT, false)) {
                    suppression.isChecked = false
                    contentSuppression.isChecked = false
                    Toast.makeText(
                        this@MainActivity,
                        "Grant recognition consent first.",
                        Toast.LENGTH_LONG
                    ).show()
                    return@setOnClickListener
                }
                prefs().edit()
                    .putBoolean(SUPPRESSION, suppression.isChecked)
                    .putBoolean(CONTENT_SUPPRESSION, contentSuppression.isChecked)
                    .apply()
                Toast.makeText(
                    this@MainActivity,
                    "Suppression setting saved.",
                    Toast.LENGTH_SHORT
                ).show()
                refresh()
            }
        })

        root.addView(TextView(this).apply {
            text = "Navigation suppression and content-surface suppression are separate settings. Content suppression places touch-blocking covers over detected Reel / Shorts containers; it does not edit Instagram or YouTube's internal view hierarchy. Detection is still experimental and must be validated on your installed app versions."
            setTextColor(getColor(R.color.secondary_text))
            textSize = 13f
            setPadding(0, 8, 0, 8)
        })
        root.addView(TextView(this).apply {
            text = "Last local recognition result"
            setTextColor(getColor(R.color.primary_text))
            textSize = 18f
            setPadding(0, 24, 0, 0)
        })
        diagnostics = TextView(this).apply {
            setTextColor(getColor(R.color.secondary_text))
            textSize = 13f
            setPadding(0, 12, 0, 24)
        }
        root.addView(diagnostics)

        root.addView(TextView(this).apply {
            text = "Detected Reel / Shorts content surfaces"
            setTextColor(getColor(R.color.primary_text))
            textSize = 18f
            setPadding(0, 12, 0, 0)
        })
        contentDiagnostics = TextView(this).apply {
            setTextColor(getColor(R.color.secondary_text))
            textSize = 13f
            setPadding(0, 8, 0, 12)
        }
        root.addView(contentDiagnostics)

        root.addView(TextView(this).apply {
            text = "Sanitized Instagram / YouTube structure"
            setTextColor(getColor(R.color.primary_text))
            textSize = 18f
            setPadding(0, 12, 0, 0)
        })
        structureDiagnostics = TextView(this).apply {
            setTextColor(getColor(R.color.secondary_text))
            textSize = 11f
            setPadding(0, 8, 0, 12)
        }
        root.addView(structureDiagnostics)
        root.addView(Button(this).apply {
            text = "Copy complete diagnostic report"
            setOnClickListener {
                val clipboard = getSystemService(CLIPBOARD_SERVICE) as ClipboardManager
                clipboard.setPrimaryClip(
                    ClipData.newPlainText("Hide Features diagnostic report", completeReport())
                )
                Toast.makeText(
                    this@MainActivity,
                    "Complete diagnostic report copied.",
                    Toast.LENGTH_SHORT
                ).show()
            }
        })
        root.addView(Button(this).apply {
            text = "Refresh diagnostics"
            setOnClickListener { refreshDiagnostics() }
        })
        setContentView(ScrollView(this).apply { addView(root) })
    }

    override fun onResume() {
        super.onResume()
        refresh()
    }

    private fun refresh() {
        val hasConsent = prefs().getBoolean(CONSENT, false)
        val serviceEnabled = isServiceEnabled()
        val suppressionEnabled = prefs().getBoolean(SUPPRESSION, false)
        status.text = when {
            !hasConsent -> "Recognition is off."
            serviceEnabled && suppressionEnabled && prefs().getBoolean(CONTENT_SUPPRESSION, false) ->
                "Recognition, navigation and content-surface suppression are enabled."
            serviceEnabled && suppressionEnabled -> "Recognition and navigation suppression are enabled."
            serviceEnabled && prefs().getBoolean(CONTENT_SUPPRESSION, false) ->
                "Recognition and content-surface suppression are enabled."
            serviceEnabled -> "Recognition enabled. Suppression is off."
            else -> "Consent saved. Enable Hide Features in Accessibility settings."
        }
        consent.isChecked = hasConsent
        suppression.isChecked = suppressionEnabled
        contentSuppression.isChecked = prefs().getBoolean(CONTENT_SUPPRESSION, false)
        refreshDiagnostics()
    }

    private fun refreshDiagnostics() {
        val data = getSharedPreferences(DIAGNOSTICS, MODE_PRIVATE)
        val pkg = data.getString("package", null)
        diagnostics.text = if (pkg == null) {
            "No recognition result yet."
        } else {
            "App: " + pkg +
                "\nVersion: " + data.getString("version", "unknown") +
                "\nNodes inspected: " + data.getInt("node_count", 0) +
                "\nCandidates: " + data.getString("candidates", "none") +
                "\nLast scan: " + android.text.format.DateFormat.format(
                    "HH:mm:ss",
                    data.getLong("updated_at", 0L)
                )
        }
        contentDiagnostics.text = data.getString(
            "content_candidates",
            "No content-surface candidate observed yet. Scan an Instagram Home Reel, an ordinary post, a YouTube Shorts shelf and a normal video card."
        )
        structureDiagnostics.text = data.getString(
            "structure_summary",
            "No structural report yet. Open the target screen in Instagram or YouTube, then return here and refresh."
        )
    }

    private fun completeReport(): String {
        val data = getSharedPreferences(DIAGNOSTICS, MODE_PRIVATE)
        return buildString {
            appendLine("Hide Features structural reconnaissance")
            appendLine("Package: " + data.getString("package", "unknown"))
            appendLine("Version: " + data.getString("version", "unknown"))
            appendLine("Event type: " + data.getInt("event_type", -1))
            appendLine("Nodes inspected: " + data.getInt("node_count", 0))
            appendLine("Navigation candidates: " + data.getString("candidates", "none"))
            appendLine("Content candidates: " + data.getString("content_candidates", "none"))
            appendLine("Updated at: " + data.getLong("updated_at", 0L))
            appendLine()
            append(data.getString("structure_summary", "No structural snapshot recorded."))
        }
    }

    private fun isServiceEnabled(): Boolean {
        val enabledServices = Settings.Secure.getString(
            contentResolver,
            Settings.Secure.ENABLED_ACCESSIBILITY_SERVICES
        ) ?: return false
        val expected = ComponentName(
            this,
            HideFeaturesAccessibilityService::class.java
        ).flattenToString()
        return TextUtils.SimpleStringSplitter(':').run {
            setString(enabledServices)
            any { it.equals(expected, true) }
        }
    }

    private fun prefs() = getSharedPreferences(PREFS, MODE_PRIVATE)

    companion object {
        private const val PREFS = "hide_features_privacy"
        private const val DIAGNOSTICS = "hide_features_diagnostics"
        private const val CONSENT = "accessibility_consent"
        private const val SUPPRESSION = "navigation_suppression_enabled"
        private const val CONTENT_SUPPRESSION = "content_suppression_enabled"
    }
}
