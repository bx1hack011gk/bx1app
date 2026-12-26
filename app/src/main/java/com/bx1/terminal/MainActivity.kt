package com.bx1.terminal

import android.Manifest
import android.app.Activity
import android.content.ComponentName
import android.content.Context
import android.content.Intent
import android.content.IntentFilter
import android.content.pm.PackageManager
import android.graphics.Color
import android.graphics.Typeface
import android.os.BatteryManager
import android.os.Build
import android.os.Bundle
import android.os.Environment
import android.os.StatFs
import android.view.Gravity
import android.view.ViewGroup
import android.widget.*
import java.io.BufferedReader
import java.io.File
import java.io.InputStreamReader

class MainActivity : Activity() {

    private lateinit var output: TextView
    private lateinit var input: EditText
    private lateinit var scroll: ScrollView

    private val green = Color.rgb(57, 255, 20)
    private val darkGreen = Color.rgb(15, 35, 15)
    private val black = Color.rgb(5, 5, 5)
    private val gray = Color.rgb(120, 120, 120)
    private val red = Color.rgb(255, 80, 80)

    private var cwd: String = "/sdcard"
    private val history = ArrayList<String>()
    private var historyIndex = -1

    private val TERMUX_PKG = "com.termux"
    private val TERMUX_SERVICE = "com.termux.app.RunCommandService"
    private val TERMUX_ACTION = "com.termux.RUN_COMMAND"
    private val TERMUX_ACTIVITY = "com.termux.app.TermuxActivity"
    private val PERM_RUN_COMMAND = "com.termux.permission.RUN_COMMAND"
    private val REQ_PERM = 1001

    private var pendingTermuxCommand: String? = null

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)

        if (!File(cwd).exists()) cwd = filesDir.absolutePath

        val root = LinearLayout(this).apply {
            orientation = LinearLayout.VERTICAL
            setPadding(14, 18, 14, 14)
            setBackgroundColor(black)
        }

        val title = TextView(this).apply {
            text = "BX1 TERMINAL PRO"
            textSize = 22f
            typeface = Typeface.MONOSPACE
            setTextColor(green)
            gravity = Gravity.CENTER
            setPadding(0, 6, 0, 2)
        }

        val subtitle = TextView(this).apply {
            text = "LOCAL SHELL + REAL TERMUX INTEGRATION"
            textSize = 10f
            typeface = Typeface.MONOSPACE
            setTextColor(green)
            gravity = Gravity.CENTER
            setPadding(0, 0, 0, 8)
        }

        val quickBar1 = LinearLayout(this).apply {
            orientation = LinearLayout.HORIZONTAL
            setPadding(0, 0, 0, 4)
        }

        val quickBar2 = LinearLayout(this).apply {
            orientation = LinearLayout.HORIZONTAL
            setPadding(0, 0, 0, 8)
        }

        scroll = ScrollView(this)

        output = TextView(this).apply {
            textSize = 13f
            typeface = Typeface.MONOSPACE
            setTextColor(green)
            setPadding(6, 8, 6, 8)
            text = buildBanner()
        }

        scroll.addView(output)
        root.addView(title)
        root.addView(subtitle)
        root.addView(quickBar1)
        root.addView(quickBar2)

        root.addView(
            scroll,
            LinearLayout.LayoutParams(
                ViewGroup.LayoutParams.MATCH_PARENT,
                0,
                1f
            )
        )

        input = EditText(this).apply {
            hint = "Command... (help | apt update | pkg install ...)"
            setHintTextColor(gray)
            setTextColor(green)
            textSize = 14f
            typeface = Typeface.MONOSPACE
            setSingleLine(true)
            setBackgroundColor(Color.rgb(20, 30, 20))
            setPadding(12, 12, 12, 12)
        }

        root.addView(input)

        val buttonRow = LinearLayout(this).apply {
            orientation = LinearLayout.HORIZONTAL
            setPadding(0, 6, 0, 0)
        }

        val runLocal = Button(this).apply {
            text = "LOCAL"
            setTextColor(green)
            setBackgroundColor(darkGreen)
            typeface = Typeface.MONOSPACE
            setOnClickListener { executeCommand(input.text.toString().trim(), forceTermux = false, forceLocal = true) }
        }

        val runTermux = Button(this).apply {
            text = "RUN TERMUX"
            setTextColor(Color.BLACK)
            setBackgroundColor(green)
            typeface = Typeface.MONOSPACE
            setOnClickListener { executeCommand(input.text.toString().trim(), forceTermux = true, forceLocal = false) }
        }

        buttonRow.addView(runLocal, LinearLayout.LayoutParams(0, ViewGroup.LayoutParams.WRAP_CONTENT, 1f))
        buttonRow.addView(runTermux, LinearLayout.LayoutParams(0, ViewGroup.LayoutParams.WRAP_CONTENT, 1f))
        root.addView(buttonRow)

        addQuickButton(quickBar1, "HELP") { executeCommand("help", false, true) }
        addQuickButton(quickBar1, "SYS") { executeCommand("sysinfo", false, true) }
        addQuickButton(quickBar1, "UP") { showPreviousHistory() }
        addQuickButton(quickBar1, "CLEAR") { executeCommand("clear", false, true) }

        addQuickButton(quickBar2, "OPEN TERMUX") { openTermuxApp() }
        addQuickButton(quickBar2, "TERMUX CHECK") { checkTermuxStatus() }
        addQuickButton(quickBar2, "ROOT") { executeCommand("root", false, false) }

        input.setOnEditorActionListener { _, _, _ ->
            executeCommand(input.text.toString().trim(), forceTermux = false, forceLocal = false)
            true
        }

        setContentView(root)
    }

    private fun addQuickButton(parent: LinearLayout, label: String, action: () -> Unit) {
        val btn = Button(this).apply {
            text = label
            textSize = 9f
            setTextColor(green)
            setBackgroundColor(darkGreen)
            typeface = Typeface.MONOSPACE
            setPadding(2, 4, 2, 4)
            setOnClickListener { action() }
        }
        val lp = LinearLayout.LayoutParams(0, ViewGroup.LayoutParams.WRAP_CONTENT, 1f)
        lp.setMargins(2, 0, 2, 0)
        parent.addView(btn, lp)
    }

    private fun buildBanner(): String = """
====================================
      BX1 TERMINAL PRO V4.0
   LOCAL MATRIX SHELL + TERMUX LINK
====================================
Commands like 'apt', 'pkg', 'python', 'git'
are auto-sent to REAL Termux.
Local commands: help, sysinfo, battery, storage, clear.

Type 'help' for full list.
Type 'termux' to open Termux.
""".trimIndent()

    private fun showPreviousHistory() {
        if (history.isEmpty()) return
        if (historyIndex <= 0) historyIndex = history.size - 1 else historyIndex--
        input.setText(history[historyIndex])
        input.setSelection(input.text.length)
    }

    private fun isTermuxInstalled(): Boolean {
        return try {
            packageManager.getPackageInfo(TERMUX_PKG, 0)
            true
        } catch (e: Exception) {
            false
        }
    }

    private fun hasTermuxPermission(): Boolean {
        return if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.M) {
            checkSelfPermission(PERM_RUN_COMMAND) == PackageManager.PERMISSION_GRANTED
        } else true
    }

    private fun requestTermuxPermission() {
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.M) {
            requestPermissions(arrayOf(PERM_RUN_COMMAND), REQ_PERM)
        }
    }

    override fun onRequestPermissionsResult(requestCode: Int, permissions: Array<out String>, grantResults: IntArray) {
        super.onRequestPermissionsResult(requestCode, permissions, grantResults)
        if (requestCode == REQ_PERM) {
            val granted = grantResults.isNotEmpty() && grantResults[0] == PackageManager.PERMISSION_GRANTED
            if (granted) {
                appendOutput("[OK] Termux RUN_COMMAND permission granted.")
                pendingTermuxCommand?.let { cmd ->
                    pendingTermuxCommand = null
                    sendToTermux(cmd)
                }
            } else {
                appendOutput("[!] Permission denied. Enable it in Settings -> Apps -> BX1 TERMINAL -> Permissions -> Termux.")
            }
        }
    }

    private fun checkTermuxStatus() {
        val installed = isTermuxInstalled()
        val perm = hasTermuxPermission()
        val msg = buildString {
            appendLine("Termux installed : $installed")
            appendLine("RUN_COMMAND perm : $perm")
            if (!installed) {
                appendLine("→ Install Termux first (F-Droid recommended).")
            } else if (!perm) {
                appendLine("→ Tap 'RUN TERMUX' to request permission.")
            } else {
                appendLine("→ Ready! Any apt/pkg/python command will run in Termux.")
            }
        }
        appendOutput("TERMUX STATUS:\n$msg")
    }

    private fun openTermuxApp() {
        if (!isTermuxInstalled()) {
            appendOutput("[!] Termux is not installed.")
            return
        }
        try {
            val intent = Intent().apply {
                component = ComponentName(TERMUX_PKG, TERMUX_ACTIVITY)
                addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
            }
            startActivity(intent)
            appendOutput("[OK] Opening Termux...")
        } catch (e: Exception) {
            appendOutput("[!] Could not open Termux: ${e.message}")
        }
    }

    private fun sendToTermux(command: String) {
        if (!isTermuxInstalled()) {
            appendOutput("[!] Termux not installed. Cannot run: $command")
            return
        }

        if (!hasTermuxPermission()) {
            pendingTermuxCommand = command
            appendOutput("[*] Requesting Termux permission... Tap Allow.")
            requestTermuxPermission()
            return
        }

        try {
            val intent = Intent().apply {
                setClassName(TERMUX_PKG, TERMUX_SERVICE)
                action = TERMUX_ACTION
                putExtra("com.termux.RUN_COMMAND_PATH", "/data/data/com.termux/files/usr/bin/bash")
                putExtra("com.termux.RUN_COMMAND_ARGUMENTS", arrayOf("-c", command))
                putExtra("com.termux.RUN_COMMAND_WORKDIR", "/data/data/com.termux/files/home")
                putExtra("com.termux.RUN_COMMAND_BACKGROUND", false)
            }
            startService(intent)
            appendOutput("[TERMUX] Sent command to Termux:\n$command")
        } catch (e: Exception) {
            appendOutput("[!] Failed sending to Termux: ${e.message}\nFallback: opening Termux...")
            openTermuxApp()
        }
    }

    private fun executeCommand(rawCommand: String, forceTermux: Boolean, forceLocal: Boolean) {
        val command = rawCommand.trim()
        if (command.isEmpty()) return

        history.add(command)
        historyIndex = history.size

        if (command == "clear") {
            output.text = "BX1 TERMINAL CLEARED\n\nbx1@android:$cwd$ "
            input.setText("")
            scrollDown()
            return
        }

        if (command == "help") {
            appendOutput(
                """
bx1@android:$cwd$ $command

LOCAL COMMANDS:
  help, clear, history, sysinfo, bx1fetch, battery, storage, root, termux, cd, pwd

TERMUX AUTO-FORWARD:
  Any command like apt, pkg, python, pip, git, nano, curl, bash, sh, ssh, sudo
  is automatically sent to REAL Termux.

BUTTONS:
  LOCAL       -> force local Android shell
  RUN TERMUX  -> force real Termux execution
  OPEN TERMUX -> directly open Termux app
""".trimIndent()
            )
            input.setText("")
            return
        }

        if (command == "termux") {
            openTermuxApp()
            input.setText("")
            return
        }

        if (command == "history") {
            val list = history.mapIndexed { i, c -> "${i + 1}  $c" }.joinToString("\n")
            appendOutput("bx1@android:$cwd$ $command\n$list")
            input.setText("")
            return
        }

        if (command == "sysinfo" || command == "bx1fetch") {
            appendOutput("bx1@android:$cwd$ $command\n" + getSystemInfo())
            input.setText("")
            return
        }

        if (command == "battery") {
            appendOutput("bx1@android:$cwd$ $command\n" + getBatteryInfo())
            input.setText("")
            return
        }

        if (command == "storage") {
            appendOutput("bx1@android:$cwd$ $command\n" + getStorageInfo())
            input.setText("")
            return
        }

        if (command == "root") {
            runLocalShell("id; su -c 'id' 2>&1")
            return
        }

        // Auto-detect Termux/Linux commands
        val firstWord = command.split(Regex("\\s+")).firstOrNull()?.lowercase() ?: ""
        val termuxCommands = setOf(
            "apt", "apt-get", "pkg", "dpkg", "python", "python3", "pip", "pip3",
            "git", "nano", "vim", "vi", "curl", "wget", "ssh", "scp", "sudo",
            "bash", "zsh", "fish", "node", "npm", "yarn", "php", "ruby", "gcc",
            "clang", "make", "cmake", "proot", "termux-setup-storage", "termux-reload-settings"
        )

        val shouldUseTermux = when {
            forceTermux -> true
            forceLocal -> false
            firstWord in termuxCommands -> true
            else -> false
        }

        if (shouldUseTermux) {
            sendToTermux(command)
            input.setText("")
            return
        }

        if (command.startsWith("cd")) {
            val target = command.removePrefix("cd").trim().ifEmpty { "/sdcard" }
            val newDir = if (target.startsWith("/")) File(target) else File(cwd, target)
            if (newDir.exists() && newDir.isDirectory) {
                cwd = newDir.canonicalPath
                appendOutput("bx1@android:$cwd$ $command")
            } else {
                appendOutput("cd: no such directory: $target")
            }
            input.setText("")
            return
        }

        runLocalShell(command)
    }

    private fun runLocalShell(command: String) {
        Thread {
            val result = try {
                val process = ProcessBuilder("/system/bin/sh", "-c", "cd \"$cwd\" && $command")
                    .redirectErrorStream(true)
                    .start()
                val reader = BufferedReader(InputStreamReader(process.inputStream))
                val sb = StringBuilder()
                var line: String?
                while (reader.readLine().also { line = it } != null) {
                    sb.append(line).append("\n")
                }
                process.waitFor()
                sb.toString().trim().ifEmpty { "(no output)" }
            } catch (e: Exception) {
                "Error: ${e.message}"
            }

            runOnUiThread {
                appendOutput("bx1@android:$cwd$ $command\n$result")
                input.setText("")
            }
        }.start()
    }

    private fun appendOutput(text: String) {
        output.append("\n$text\n")
        scrollDown()
    }

    private fun scrollDown() {
        scroll.post { scroll.fullScroll(ScrollView.FOCUS_DOWN) }
    }

    private fun getSystemInfo(): String {
        val abis = Build.SUPPORTED_ABIS?.joinToString(", ") ?: "unknown"
        val totalRam = try {
            File("/proc/meminfo").readLines().firstOrNull { it.startsWith("MemTotal:") }
                ?.split(Regex("\\s+"))?.getOrNull(1)?.toLongOrNull()?.div(1024) ?: 0
        } catch (e: Exception) { 0 }
        val availRam = try {
            File("/proc/meminfo").readLines().firstOrNull { it.startsWith("MemAvailable:") }
                ?.split(Regex("\\s+"))?.getOrNull(1)?.toLongOrNull()?.div(1024) ?: 0
        } catch (e: Exception) { 0 }

        return """
==============================
        BX1 SYSTEM INFO
==============================
DEVICE      : ${Build.MANUFACTURER} ${Build.MODEL}
ANDROID     : ${Build.VERSION.RELEASE} (API ${Build.VERSION.SDK_INT})
ABIS        : $abis
KERNEL      : ${System.getProperty("os.version")}
RAM TOTAL   : $totalRam MB
RAM FREE    : $availRam MB
${getStorageInfo()}
CPU CORES   : ${Runtime.getRuntime().availableProcessors()}
TERMUX      : installed=${isTermuxInstalled()} perm=${hasTermuxPermission()}
CWD         : $cwd
==============================
""".trimIndent()
    }

    private fun getBatteryInfo(): String {
        val intent = registerReceiver(null, IntentFilter(Intent.ACTION_BATTERY_CHANGED))
        val level = intent?.getIntExtra(BatteryManager.EXTRA_LEVEL, -1) ?: -1
        val scale = intent?.getIntExtra(BatteryManager.EXTRA_SCALE, -1) ?: -1
        val temp = intent?.getIntExtra(BatteryManager.EXTRA_TEMPERATURE, -1) ?: -1
        val voltage = intent?.getIntExtra(BatteryManager.EXTRA_VOLTAGE, -1) ?: -1
        val percent = if (level >= 0 && scale > 0) (level * 100 / scale) else -1
        return "BATTERY: $percent% | Temp: ${temp / 10.0}°C | Voltage: ${voltage} mV"
    }

    private fun getStorageInfo(): String {
        return try {
            val stat = StatFs(Environment.getDataDirectory().path)
            val free = stat.availableBytes / (1024L * 1024L * 1024L)
            val total = stat.totalBytes / (1024L * 1024L * 1024L)
            "STORAGE FREE: $free GB / TOTAL: $total GB"
        } catch (e: Exception) {
            "Storage info unavailable"
        }
    }
}
