#!/data/data/com.termux/files/usr/bin/bash

set -e

PROJECT="$HOME/BX1_TERMINAL"
cd "$PROJECT"

echo "================================"
echo "       BX1 TERMINAL"
echo "       MATRIX BUILDER"
echo "================================"

mkdir -p app/src/main/java/com/bx1/terminal

# Root Gradle
cat > build.gradle <<'GRADLE'
plugins {
    id 'com.android.application' version '8.7.3' apply false
    id 'org.jetbrains.kotlin.android' version '2.0.21' apply false
}
GRADLE

# Settings
cat > settings.gradle <<'GRADLE'
pluginManagement {
    repositories {
        google()
        mavenCentral()
        gradlePluginPortal()
    }
}
dependencyResolutionManagement {
    repositoriesMode.set(RepositoriesMode.FAIL_ON_PROJECT_REPOS)
    repositories {
        google()
        mavenCentral()
    }
}
rootProject.name = 'BX1_TERMINAL'
include ':app'
GRADLE

# App Gradle
cat > app/build.gradle <<'GRADLE'
plugins {
    id 'com.android.application'
    id 'org.jetbrains.kotlin.android'
}

android {
    namespace 'com.bx1.terminal'
    compileSdk 35

    defaultConfig {
        applicationId 'com.bx1.terminal'
        minSdk 23
        targetSdk 35
        versionCode 1
        versionName '1.0'
    }
}
GRADLE

# Manifest
cat > app/src/main/AndroidManifest.xml <<'XML'
<manifest xmlns:android="http://schemas.android.com/apk/res/android">
    <application
        android:theme="@android:style/Theme.Material.NoActionBar"
        android:label="BX1 TERMINAL"
        android:usesCleartextTraffic="false">
        <activity
            android:name=".MainActivity"
            android:exported="true">
            <intent-filter>
                <action android:name="android.intent.action.MAIN"/>
                <category android:name="android.intent.category.LAUNCHER"/>
            </intent-filter>
        </activity>
    </application>
</manifest>
XML

# Main Activity
cat > app/src/main/java/com/bx1/terminal/MainActivity.kt <<'KOTLIN'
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
            singleLine = true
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
KOTLIN

echo
echo "[+] PROJECT FILES CREATED"

# Check build tools
if ! command -v gradle >/dev/null 2>&1; then
    echo "[!] Gradle is not installed."
    echo "[!] Project created, APK build needs Gradle."
    exit 2
fi

SDK="${ANDROID_HOME:-${ANDROID_SDK_ROOT:-}}"

if [ -z "$SDK" ] || [ ! -d "$SDK/platforms/android-35" ]; then
    echo "[!] Android SDK Platform 35 not found."
    echo "[!] APK not built. SDK must be configured."
    exit 3
fi

echo "[+] Starting APK build..."

gradle --no-daemon assembleDebug

APK="$PROJECT/app/build/outputs/apk/debug/app-debug.apk"

if [ -f "$APK" ]; then
    echo
    echo "================================"
    echo "       BUILD SUCCESS!"
    echo "================================"
    echo "APK: $APK"
    ls -lh "$APK"
else
    echo "[!] Build finished but APK was not found."
    exit 4
fi
