package com.example.autorefresh

import android.content.Intent
import android.net.Uri
import android.os.Bundle
import android.provider.Settings
import android.widget.Button
import android.widget.EditText
import android.widget.LinearLayout
import android.widget.TextView
import android.widget.Toast
import androidx.appcompat.app.AppCompatActivity

class MainActivity : AppCompatActivity() {

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)

        val layout = LinearLayout(this).apply {
            orientation = LinearLayout.VERTICAL
            setPadding(48, 80, 48, 48)
        }

        val title = TextView(this).apply {
            text = "App Auto Refresh Setup"
            textSize = 22f
        }
        layout.addView(title)

        val etPkg = EditText(this).apply {
            hint = "Target App Package (optional)"
            setText(RefreshState.targetPackage)
        }
        layout.addView(etPkg)

        val btnOverlay = Button(this).apply {
            text = "1. Allow Overlay Permission"
            setOnClickListener {
                startActivity(
                    Intent(
                        Settings.ACTION_MANAGE_OVERLAY_PERMISSION,
                        Uri.parse("package:$packageName")
                    )
                )
            }
        }
        layout.addView(btnOverlay)

        val btnAccessibility = Button(this).apply {
            text = "2. Enable Accessibility Service"
            setOnClickListener {
                startActivity(Intent(Settings.ACTION_ACCESSIBILITY_SETTINGS))
            }
        }
        layout.addView(btnAccessibility)

        val btnStart = Button(this).apply {
            text = "3. Show Floating Bubble & Launch App"
            setOnClickListener {
                if (!Settings.canDrawOverlays(this@MainActivity)) {
                    Toast.makeText(this@MainActivity, "Pehle Overlay allow karein", Toast.LENGTH_SHORT).show()
                    return@setOnClickListener
                }
                val pkg = etPkg.text.toString().trim()
                if (pkg.isNotEmpty()) RefreshState.targetPackage = pkg

                startService(Intent(this@MainActivity, RefreshBubbleService::class.java))
                if (pkg.isNotEmpty()) {
                    packageManager.getLaunchIntentForPackage(pkg)?.let { startActivity(it) }
                }
            }
        }
        layout.addView(btnStart)

        setContentView(layout)
    }
}
