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
    private lateinit var diagnostics: TextView
    private lateinit var structureDiagnostics: TextView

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
                val ok = consent.isChecked
                prefs().edit().putBoolean(CONSENT, ok).apply()
                if (ok) startActivity(Intent(Settings.ACTION_ACCESSIBILITY_SETTINGS))
                else {
                    prefs().edit().putBoolean(SUPPRESSION, false).apply()
                    suppression.isChecked = false
                    Toast.makeText(this@MainActivity, "Recognition and suppression disabled.", Toast.LENGTH_LONG).show()
                    refresh()
                }
            }
        })
        suppression = CheckBox(this).apply {
            text = "Enable navigation suppression (Instagram Reels, Instagram Explore and YouTube Shorts tabs)."
            isChecked = prefs().getBoolean(SUPPRESSION, false)
            setPadding(0, 18, 0, 8)
        }
        root.addView(suppression)
        root.addView(Button(this).apply {
            text = "Apply suppression setting"
            setOnClickListener {
                if (suppression.isChecked && !prefs().getBoolean(CONSENT, false)) {
                    suppression.isChecked = false
                    Toast.makeText(this@MainActivity, "Grant recognition consent first.", Toast.LENGTH_LONG).show()
                    return@setOnClickListener
                }
                prefs().edit().putBoolean(SUPPRESSION, suppression.isChecked).apply()
                Toast.makeText(this@MainActivity, "Suppression setting saved.", Toast.LENGTH_SHORT).show()
                refresh()
            }
        })
        root.addView(TextView(this).apply {
            text = "Current prototype covers detected navigation controls only. Instagram feed Reels and the Explore destination are not yet suppressed. The structural report below helps identify the actual Instagram screen containers before enabling those filters."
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
            text = "Copy structural report"
            setOnClickListener {
                val clipboard = getSystemService(CLIPBOARD_SERVICE) as ClipboardManager
                clipboard.setPrimaryClip(
                    ClipData.newPlainText("Hide Features structural report", structureDiagnostics.text)
                )
                Toast.makeText(this@MainActivity, "Structural report copied.", Toast.LENGTH_SHORT).show()
            }
        })
        root.addView(Button(this).apply {
            text = "Refresh diagnostics"
            setOnClickListener { refreshDiagnostics() }
        })
        setContentView(ScrollView(this).apply { addView(root) })
    }

    override fun onResume() { super.onResume(); refresh() }

    private fun refresh() {
        val c = prefs().getBoolean(CONSENT, false)
        val e = enabled()
        val s = prefs().getBoolean(SUPPRESSION, false)
        status.text = when {
            !c -> "Recognition is off."
            e && s -> "Recognition and navigation suppression are enabled."
            e -> "Recognition enabled. Suppression is off."
            else -> "Consent saved. Enable Hide Features in Accessibility settings."
        }
        consent.isChecked = c
        suppression.isChecked = s
        refreshDiagnostics()
    }

    private fun refreshDiagnostics() {
        val p = getSharedPreferences("hide_features_diagnostics", MODE_PRIVATE)
        val pkg = p.getString("package", null)
        diagnostics.text = if (pkg == null) "No recognition result yet." else
            "App: " + pkg + "\nVersion: " + p.getString("version", "unknown") +
                "\nNodes inspected: " + p.getInt("node_count", 0) +
                "\nCandidates: " + p.getString("candidates", "none") +
                "\nLast scan: " + android.text.format.DateFormat.format(
                    "HH:mm:ss", p.getLong("updated_at", 0L)
                )
        structureDiagnostics.text = p.getString(
            "structure_summary",
            "No structural report yet. Open Instagram, visit Home, Explore and Reels, then return here and refresh."
        )
    }

    private fun enabled(): Boolean {
        val raw = Settings.Secure.getString(
            contentResolver, Settings.Secure.ENABLED_ACCESSIBILITY_SERVICES
        ) ?: return false
        val expected = ComponentName(
            this, HideFeaturesAccessibilityService::class.java
        ).flattenToString()
        return TextUtils.SimpleStringSplitter(':').run {
            setString(raw)
            any { it.equals(expected, true) }
        }
    }

    private fun prefs() = getSharedPreferences("hide_features_privacy", MODE_PRIVATE)

    companion object {
        private const val CONSENT = "accessibility_consent"
        private const val SUPPRESSION = "navigation_suppression_enabled"
    }
}
