#!/usr/bin/env bash
set -euo pipefail

app_id=id.ridhozahrann.nextdns.debug
component="$app_id/id.ridhozahrann.nextdns.MainActivity"
report="$RUNNER_TEMP/nextdns-startup-memory.txt"

adb install -r app/build/outputs/apk/debug/app-debug.apk
adb shell pm clear "$app_id"
for attempt in 1 2 3; do
  adb shell am force-stop "$app_id"
  echo "Process-cold startup sample $attempt" | tee -a "$report"
  adb shell am start -W -n "$component" | tee -a "$report"
done
sleep 3
adb shell pidof "$app_id"
adb shell dumpsys meminfo "$app_id" | tee -a "$report"
