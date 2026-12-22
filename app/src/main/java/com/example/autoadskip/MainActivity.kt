package com.example.autoadskip

import android.app.Activity
import android.app.AlertDialog
import android.os.Bundle
import android.content.Intent
import android.provider.Settings
import android.widget.*

class MainActivity : Activity() {

    private val prefs by lazy {
        getSharedPreferences("AutoAdSkip", MODE_PRIVATE)
    }

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)

        showMainScreen()

        if (!prefs.getBoolean("disclosure_accepted", false)) {
            showDisclosure()
        }
    }

    private fun showDisclosure() {

        AlertDialog.Builder(this)
            .setTitle("Accessibility Permission")
            .setMessage(
                "Auto Ad Skip uses Android Accessibility " +
                "to inspect visible button labels in other apps " +
                "and click matching Skip Ad buttons. " +
                "This information is processed on this device " +
                "and is not transmitted by this app. " +
                "You control whether the service is enabled."
            )
            .setPositiveButton("I Agree") { _, _ ->
                prefs.edit()
                    .putBoolean("disclosure_accepted", true)
                    .apply()
            }
            .setNegativeButton("Not Now") { _, _ ->
                finish()
            }
            .setCancelable(false)
            .show()
    }

    private fun showMainScreen() {

        val layout = LinearLayout(this).apply {
            orientation = LinearLayout.VERTICAL
            setPadding(40, 60, 40, 40)
        }

        val title = TextView(this).apply {
            text = "AUTO AD SKIP"
            textSize = 26f
        }

        val description = TextView(this).apply {
            text = "Automatically click supported Skip Ad buttons."
            textSize = 16f
        }

        val autoSwitch = Switch(this).apply {
            text = "Auto Skip"
            textSize = 18f
            isChecked = prefs.getBoolean(
                "auto_skip_enabled", false
            )

            setOnCheckedChangeListener { _, enabled ->
                prefs.edit()
                    .putBoolean("auto_skip_enabled", enabled)
                    .apply()
            }
        }

        val settingsButton = Button(this).apply {
            text = "Enable Accessibility Service"

            setOnClickListener {
                if (
                    prefs.getBoolean(
                        "disclosure_accepted", false
                    )
                ) {
                    startActivity(
                        Intent(Settings.ACTION_ACCESSIBILITY_SETTINGS)
                    )
                } else {
                    showDisclosure()
                }
            }
        }

        val note = TextView(this).apply {
            text = "\nEnable the service in Android Settings. " +
                "Auto Skip will work only when both settings are enabled."
            textSize = 14f
        }

        layout.addView(title)
        layout.addView(description)
        layout.addView(autoSwitch)
        layout.addView(settingsButton)
        layout.addView(note)

        setContentView(layout)
    }
}
