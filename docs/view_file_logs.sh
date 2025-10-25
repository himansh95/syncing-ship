#!/bin/bash

echo "📄 Syncing Ship - View File Logs"
echo "================================="
echo ""

# Check if device is connected
DEVICE=$(adb devices | grep -w "device" | head -1 | awk '{print $1}')

if [ -z "$DEVICE" ]; then
    echo "❌ No device found!"
    exit 1
fi

echo "✅ Device: $DEVICE"
echo ""

# Get the log file from the device
LOG_PATH="/storage/emulated/0/Android/data/com.syncingship.app/files/background_sync_logs.txt"

echo "📥 Fetching log file from device..."
echo "Path: $LOG_PATH"
echo ""

# Try to pull the file
adb shell "cat '$LOG_PATH'" 2>/dev/null

if [ $? -ne 0 ]; then
    echo ""
    echo "⚠️  Could not read log file. Possible reasons:"
    echo "  1. App hasn't been opened yet (log file not created)"
    echo "  2. No sync has occurred yet"
    echo "  3. File path changed"
    echo ""
    echo "Trying to list files in app directory..."
    adb shell "ls -la /storage/emulated/0/Android/data/com.syncingship.app/files/"
fi
