#!/usr/bin/env bash
set -euo pipefail

SCRIPT_DIR="$(cd "$(dirname "${BASH_SOURCE[0]}")" && pwd)"
SDK_ROOT="${ANDROID_SDK_ROOT:-${ANDROID_HOME:-/home/bhaashik/Android/Sdk}}"
ADB_BIN="$SDK_ROOT/platform-tools/adb"
AVD_NAME="${1:-Pixel_2}"

if [[ ! -x "$ADB_BIN" ]]; then
  echo "adb binary not found at: $ADB_BIN" >&2
  exit 1
fi

while read -r serial _; do
  [[ "$serial" == emulator-* ]] || continue
  running_avd="$("$ADB_BIN" -s "$serial" shell getprop ro.boot.qemu.avd_name 2>/dev/null | tr -d '\r')"
  if [[ -z "$running_avd" ]]; then
    running_avd="$("$ADB_BIN" -s "$serial" shell getprop qemu.avd_name 2>/dev/null | tr -d '\r')"
  fi
  if [[ "$running_avd" == "$AVD_NAME" ]]; then
    echo "Stopping AVD '$AVD_NAME' on $serial"
    "$ADB_BIN" -s "$serial" emu kill >/dev/null 2>&1 || true
  fi
done < <("$ADB_BIN" devices | tail -n +2)

sleep 2
exec "$SCRIPT_DIR/run-pixel2-emulator.sh" "$AVD_NAME"
