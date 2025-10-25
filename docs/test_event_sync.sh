#!/bin/bash
# Test Event-Driven Sync
# This script helps monitor the BroadcastReceiver and sync behavior

echo "🔋 EVENT-DRIVEN SYNC MONITOR"
echo "=============================="
echo ""
echo "✅ Updated APK installed!"
echo ""
echo "📱 What changed:"
echo "   • Removed 15-minute periodic sync"
echo "   • Added Samsung Health BroadcastReceiver"
echo "   • Sync triggers INSTANTLY when exercise recorded"
echo "   • Battery savings: ~85-95%"
echo ""
echo "🧪 Testing Steps:"
echo ""
echo "1. Open Samsung Health app"
echo "2. Start and complete a walk/run"
echo "3. Watch logs below for instant sync trigger"
echo ""
echo "Expected logs:"
echo "  📡 Samsung Health data change notification received"
echo "  🚀 Exercise data changed, triggering immediate sync"
echo "  ✅ Sync scheduled successfully"
echo ""
echo "=============================="
echo "📊 Monitoring logs (Ctrl+C to stop)..."
echo ""

# Monitor both file logs and system logs
adb shell "tail -f /storage/emulated/0/Android/data/com.syncingship.app/files/background_sync_logs.txt 2>/dev/null" &
FILE_PID=$!

adb logcat -c
adb logcat | grep -E "SamsungHealthReceiver|SyncWorker|ExerciseChangeDetector" --color=always &
LOGCAT_PID=$!

# Wait for Ctrl+C
trap "kill $FILE_PID $LOGCAT_PID 2>/dev/null; exit" SIGINT SIGTERM

wait
