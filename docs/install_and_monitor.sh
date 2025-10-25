#!/bin/bash

echo "🔧 Syncing Ship - Install & Monitor Script"
echo "=========================================="
echo ""

# Check if device is connected
echo "📱 Checking for connected device..."
DEVICE=$(adb devices | grep -w "device" | head -1 | awk '{print $1}')

if [ -z "$DEVICE" ]; then
    echo "❌ No device found!"
    echo ""
    echo "Please ensure:"
    echo "  1. USB debugging is enabled on your phone"
    echo "  2. Phone is connected via USB"
    echo "  3. You've authorized this computer on the phone"
    echo ""
    exit 1
fi

echo "✅ Device found: $DEVICE"
echo ""

# Install the APK
echo "📦 Installing updated APK..."
adb install -r app/build/outputs/apk/debug/app-debug.apk

if [ $? -eq 0 ]; then
    echo "✅ APK installed successfully!"
    echo ""
else
    echo "❌ Installation failed!"
    exit 1
fi

# Clear old logs
echo "🧹 Clearing old logcat buffer..."
adb logcat -c

echo ""
echo "📊 Starting log monitoring..."
echo "Press Ctrl+C to stop"
echo ""
echo "=========================================="
echo ""

# Monitor logs with color-coded output
adb logcat -v time | grep --line-buffered -E "(ExerciseChangeDetector|UploadQueueDatabase|SyncWorker|FileLogger)" | while read line; do
    # Color code based on emoji/content
    if [[ $line == *"🔥"* ]] || [[ $line == *"DESTRUCTIVE MIGRATION"* ]]; then
        echo -e "\033[1;31m$line\033[0m"  # Red
    elif [[ $line == *"⚠️"* ]] || [[ $line == *"FIRST SYNC"* ]]; then
        echo -e "\033[1;33m$line\033[0m"  # Yellow
    elif [[ $line == *"✅"* ]] || [[ $line == *"SAVED"* ]] || [[ $line == *"VERIFIED"* ]]; then
        echo -e "\033[1;32m$line\033[0m"  # Green
    elif [[ $line == *"📖"* ]] || [[ $line == *"Retrieved stored token"* ]]; then
        echo -e "\033[1;36m$line\033[0m"  # Cyan
    elif [[ $line == *"🔄"* ]] || [[ $line == *"CHANGE DETECTION START"* ]]; then
        echo -e "\033[1;35m$line\033[0m"  # Magenta
    else
        echo "$line"
    fi
done
