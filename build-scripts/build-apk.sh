#!/usr/bin/env bash
set -euo pipefail

echo "=== Building Lisa AI Debug APK ==="
gradle testDebugUnitTest assembleDebug --no-daemon --stacktrace

APK="app/build/outputs/apk/debug/app-debug.apk"
if [ -f "$APK" ]; then
  echo ""
  echo "SUCCESS! Debug APK generated at:"
  echo "  $APK"
  ls -lh "$APK"
else
  echo "APK not found at $APK"
  exit 1
fi
