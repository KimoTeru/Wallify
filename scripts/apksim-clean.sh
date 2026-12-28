#!/bin/bash
# Opens apksim with the app as after the first install: a running apksim refuses to erase the data of its app.
# The APK is the one the device was set up with (docs/setup/commands.md § Android without a phone).
set -euo pipefail

# Android Studio opened from the Dock does not know the folder of Homebrew.
export PATH="/opt/homebrew/bin:$PATH"
name="${1:-apksim_phone}"
device="$HOME/.android/avd/$name.avd"
start="$device/environments/apksim-emulator"
[[ -x "$start" ]] || { echo "No device $name: see docs/setup/commands.md § Android without a phone" >&2; exit 1; }

pid=$(apksim avd list | awk -F'\t' -v name="$name" '$1 == name' | sed -nE 's/.*running \(pid ([0-9]+)\).*/\1/p')
if [[ -n "$pid" ]]; then
    kill "$pid"
    for _ in {1..50}; do kill -0 "$pid" 2>/dev/null || break; sleep 0.2; done
    if kill -0 "$pid" 2>/dev/null; then echo "apksim ($pid) does not close" >&2; exit 1; fi
fi

# This is what Wipe Data of Android Studio does: without the file the next start erases the data.
rm -f "$device/apksim-app-data"
nohup "$start" -avd "$name" >/dev/null 2>&1 &
echo "$name starts from scratch"