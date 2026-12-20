#!/bin/sh
set -eu
cd "$(dirname "$0")/.."
mkdir -p build/checks
javac -d build/checks src/main/java/dev/local/probe/Detector.java checks/DetectorTest.java
java -cp build/checks dev.local.probe.DetectorTest
apk=$(find build/outputs/apk/debug -name '*.apk' | head -1)
tools="$ANDROID_HOME/build-tools/35.0.0"
"$tools/apksigner" verify --verbose "$apk"
perms=$("$tools/aapt" dump permissions "$apk" | sed -n "s/^uses-permission: name='\([^']*\)'.*/\1/p" | sort)
echo "$perms"
test "$perms" = "android.permission.FOREGROUND_SERVICE
android.permission.FOREGROUND_SERVICE_MEDIA_PROJECTION"
shasum -a 256 "$apk"
