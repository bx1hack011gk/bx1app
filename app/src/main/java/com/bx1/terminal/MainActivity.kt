package com.bx1.terminal

import android.app.Activity
import android.os.Bundle
import android.graphics.Color
import android.view.Gravity
import android.view.ViewGroup
import android.widget.*

class MainActivity : Activity() {

    private lateinit var output: TextView
    private lateinit var input: EditText

    private val green = Color.rgb(57, 255, 20)
    private val black = Color.rgb(5, 5, 5)

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)

        val root = LinearLayout(this).apply {
            orientation = LinearLayout.VERTICAL
            setPadding(16, 20, 16, 16)
            setBackgroundColor(black)
        }

        val title = TextView(this).apply {
            text = "BX1 TERMINAL"
            textSize = 25f
            setTextColor(green)
            gravity = Gravity.CENTER
            setPadding(0, 12, 0, 20)
        }

        val subtitle = TextView(this).apply {
            text = "ANDROID MATRIX SHELL  |  V1.0"
            textSize = 11f
            setTextColor(green)
            gravity = Gravity.CENTER
        }

        val scroll = ScrollView(this)

        output = TextView(this).apply {
            textSize = 14f
            setTextColor(green)
            setPadding(8, 12, 8, 12)
            text = """
BX1 SYSTEM ONLINE
-------------------------
Type help to see commands.

bx1@android:~$
""".trimIndent()
        }

        scroll.addView(output)
        root.addView(title)
        root.addView(subtitle)

        root.addView(
            scroll,
            LinearLayout.LayoutParams(
                ViewGroup.LayoutParams.MATCH_PARENT,
                0,
                1f
            )
        )

        input = EditText(this).apply {
            hint = "Enter command..."
            setHintTextColor(Color.GRAY)
            setTextColor(green)
            textSize = 16f
            setSingleLine(true)
            setBackgroundColor(Color.rgb(20, 30, 20))
        }

        root.addView(input)

        val run = Button(this).apply {
            text = "EXECUTE"
            setTextColor(green)
            setBackgroundColor(Color.rgb(15, 35, 15))
        }

        root.addView(run)

        run.setOnClickListener {
            executeCommand(input.text.toString().trim())
        }

        input.setOnEditorActionListener { _, _, _ ->
            executeCommand(input.text.toString().trim())
            true
        }

        setContentView(root)
    }

    private fun executeCommand(command: String) {
        if (command.isEmpty()) return

        val parts = command.split(Regex("\\s+"), limit = 2)
        val result = when (parts[0]) {
            "help" ->
                "Commands: help, clear, pwd, date, whoami, ls, echo"

            "pwd" -> filesDir.absolutePath

            "date" -> java.util.Date().toString()

            "whoami" -> "bx1-user"

            "ls" ->
                filesDir.list()?.joinToString("\n") ?: "Empty"

            "echo" -> parts.getOrNull(1) ?: ""

            "clear" -> {
                output.text = "BX1 TERMINAL CLEARED\n"
                input.text.clear()
                return
            }

            else -> "Command not available in this version."
        }

        output.append("\n bx1@android:~$ $command\n$result\n")
        input.text.clear()
    }
}
