#!/data/data/com.termux/files/usr/bin/bash

set -e

PROJECT="$HOME/BX1_TERMINAL"
cd "$PROJECT" || exit 1

echo "================================"
echo "       BX1 ONLINE BUILDER"
echo "================================"

# Check project
if [ ! -f app/build.gradle ]; then
    echo "[ERROR] Android project not found!"
    exit 1
fi

# Ignore local and sensitive files
cat >> .gitignore <<'GITIGNORE'

.gradle/
**/build/
local.properties
*.jks
*.keystore
.env
GITIGNORE

# Create GitHub Actions workflow
mkdir -p .github/workflows

cat > .github/workflows/android.yml <<'YAML'
name: BX1 APK Builder

on:
  push:
    branches: [main, master]
  workflow_dispatch:

permissions:
  contents: read

jobs:
  build:
    runs-on: ubuntu-latest

    steps:
      - name: Checkout
        uses: actions/checkout@v4

      - name: Java 17
        uses: actions/setup-java@v4
        with:
          distribution: temurin
          java-version: '17'

      - name: Gradle 8.9
        uses: gradle/actions/setup-gradle@v4
        with:
          gradle-version: '8.9'

      - name: Android SDK
        uses: android-actions/setup-android@v3

      - name: Install Android SDK
        run: sdkmanager "platforms;android-35" "build-tools;35.0.0"

      - name: Build APK
        run: gradle --no-daemon clean assembleDebug

      - name: Upload APK
        uses: actions/upload-artifact@v4
        with:
          name: BX1-TERMINAL-APK
          path: app/build/outputs/apk/debug/*.apk
          if-no-files-found: error
YAML

# Git setup
git config user.name "BX1 Builder"
git config user.email "bx1-builder@users.noreply.github.com"

git add -A

if ! git diff --cached --quiet; then
    git commit -m "Configure BX1 online APK builder"
fi

# Create public repository if no remote exists
if ! git remote get-url origin >/dev/null 2>&1; then
    if command -v gh >/dev/null 2>&1 && gh auth status >/dev/null 2>&1; then
        gh repo create BX1-TERMINAL --public --source=. --remote=origin --push
    else
        echo "[ERROR] GitHub login or repository remote missing."
        echo "Install gh: pkg install gh"
        echo "Then login: gh auth login"
        exit 1
    fi
else
    BRANCH=$(git branch --show-current)
    git push -u origin "$BRANCH"
fi

echo "================================"
echo "   BX1 BUILD UPLOADED"
echo "================================"
echo "Open GitHub -> Actions"
echo "Wait for APK build to finish."
