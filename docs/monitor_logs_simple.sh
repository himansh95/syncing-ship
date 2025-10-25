#!/bin/bash

echo "📊 Starting Enhanced Log Monitor"
echo "================================"
echo ""
echo "Waiting for logs from Syncing Ship app..."
echo "Press Ctrl+C to stop"
echo ""

# Start real-time log monitoring
adb logcat -v time '*:S' \
    ExerciseChangeDetector:* \
    SyncWorker:* \
    UploadQueueDatabase:* \
    FileLogger:* \
    NotificationHelper:*
