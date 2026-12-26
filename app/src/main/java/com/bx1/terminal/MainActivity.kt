package com.bx1.terminal

import android.app.Activity
import android.content.Intent
import android.os.Bundle
import android.widget.Button
import android.widget.LinearLayout
import android.widget.TextView

class MainActivity : Activity() {
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)

        val layout = LinearLayout(this).apply {
            orientation = LinearLayout.VERTICAL
            setPadding(40, 40, 40, 40)
        }

        val status = TextView(this).apply {
            text = "BX1 TERMINAL READY\nTermux Integration Active"
            textSize = 18f
        }

        val btn = Button(this).apply {
            text = "Run Termux Command"
            setOnClickListener {
                val intent = Intent("com.termux.RUN_COMMAND").apply {
                    setPackage("com.termux")
                    putExtra("com.termux.RUN_COMMAND_PATH", "/data/data/com.termux/files/usr/bin/bash")
                    putExtra("com.termux.RUN_COMMAND_ARGUMENTS", arrayOf("-c", "echo 'BX1 Connected to Termux'"))
                    putExtra("com.termux.RUN_COMMAND_BACKGROUND", false)
                }
                try {
                    startActivity(intent)
                } catch (e: Exception) {
                    status.text = "Termux not found or permission denied"
                }
            }
        }

        layout.addView(status)
        layout.addView(btn)
        setContentView(layout)
    }
}
