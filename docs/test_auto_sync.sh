#!/bin/bash
#
# Test script to verify automatic exercise detection works
# This tests the full flow: Samsung Health → Detection → Queue → Upload
#

echo "=================================================="
echo "Testing Automatic Exercise Detection & Upload"
echo "=================================================="
echo ""

# Colors
GREEN='\033[0;32m'
BLUE='\033[0;34m'
YELLOW='\033[1;33m'
NC='\033[0m' # No Color

echo -e "${BLUE}Step 1: Installing latest APK...${NC}"
./gradlew installDebug
if [ $? -ne 0 ]; then
    echo -e "${YELLOW}Failed to install. Trying to build first...${NC}"
    ./gradlew assembleDebug && adb install -r app/build/outputs/apk/debug/app-debug.apk
fi

echo ""
echo -e "${BLUE}Step 2: Launching app...${NC}"
adb shell am start -n com.syncingship.app/.activity.HealthMainActivity

echo ""
echo -e "${BLUE}Step 3: Checking if auto-sync is enabled...${NC}"
adb shell "run-as com.syncingship.app cat /data/data/com.syncingship.app/shared_prefs/sync_preferences.xml 2>/dev/null || echo 'Preferences not found yet'"

echo ""
echo -e "${BLUE}Step 4: Checking WorkManager tasks...${NC}"
adb shell dumpsys jobscheduler | grep -A10 "com.syncingship.app" | head -20

echo ""
echo -e "${GREEN}========================================${NC}"
echo -e "${GREEN}Now complete an exercise in Samsung Health!${NC}"
echo -e "${GREEN}========================================${NC}"
echo ""
echo "The app will detect it within 15-30 minutes."
echo "You can force an immediate check by:"
echo "  1. Opening the app"
echo "  2. Tapping 'Sync Now' button"
echo ""
echo -e "${BLUE}Monitoring logs (press Ctrl+C to stop)...${NC}"
echo ""
echo "Watch for these messages:"
echo "  - 'Detected and queued N new exercise(s)'"
echo "  - 'Successfully uploaded [Exercise Name]'"
echo ""
echo "---"

# Monitor relevant logs
adb logcat -c  # Clear logs first
adb logcat | grep -E "(SyncWorker|ExerciseChangeDetector|StravaUploader|SyncingShipApp)" --color=always
