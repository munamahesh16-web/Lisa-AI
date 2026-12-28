#!/data/data/com.termux/files/usr/bin/bash
set -euo pipefail

echo "=== Lisa AI • Termux Android Build Setup ==="
pkg update -y
pkg install -y openjdk-17 gradle git curl unzip aapt2

if [ ! -d "$HOME/android-sdk/cmdline-tools/latest" ]; then
  echo "Installing Android SDK command-line tools..."
  mkdir -p "$HOME/android-sdk/cmdline-tools"
  echo "Download Linux cmdline-tools from https://developer.android.com/studio#command-line-tools-only"
  echo "Extract into: $HOME/android-sdk/cmdline-tools/latest"
fi

echo ""
echo "Add to ~/.bashrc:"
echo '  export JAVA_HOME=/data/data/com.termux/files/usr/lib/jvm/java-17-openjdk'
echo '  export ANDROID_HOME=$HOME/android-sdk'
echo '  export PATH=$ANDROID_HOME/cmdline-tools/latest/bin:$ANDROID_HOME/platform-tools:$PATH'
echo ""
echo "Then install SDK packages:"
echo '  sdkmanager --licenses'
echo '  sdkmanager "platform-tools" "platforms;android-35" "build-tools;35.0.0"'
echo ""
echo "Note on Termux ARM64: if AAPT2 fails, override in gradle.properties:"
echo '  android.aapt2FromMavenOverride=/data/data/com.termux/files/usr/bin/aapt2'
