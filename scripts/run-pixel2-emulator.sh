#!/usr/bin/env bash
set -euo pipefail

SDK_ROOT="${ANDROID_SDK_ROOT:-${ANDROID_HOME:-/home/bhaashik/Android/Sdk}}"
EMULATOR_BIN="$SDK_ROOT/emulator/emulator"
ADB_BIN="$SDK_ROOT/platform-tools/adb"
AVD_NAME="${1:-Pixel_2}"

if [[ ! -x "$EMULATOR_BIN" ]]; then
  echo "Emulator binary not found at: $EMULATOR_BIN" >&2
  exit 1
fi

if [[ -x "$ADB_BIN" ]]; then
  while read -r serial _; do
    [[ "$serial" == emulator-* ]] || continue
    running_avd="$("$ADB_BIN" -s "$serial" shell getprop ro.boot.qemu.avd_name 2>/dev/null | tr -d '\r')"
    if [[ -z "$running_avd" ]]; then
      running_avd="$("$ADB_BIN" -s "$serial" shell getprop qemu.avd_name 2>/dev/null | tr -d '\r')"
    fi
    if [[ "$running_avd" == "$AVD_NAME" ]]; then
      echo "AVD '$AVD_NAME' is already running on $serial"
      exit 0
    fi
  done < <("$ADB_BIN" devices | tail -n +2)
fi

echo "Launching AVD: $AVD_NAME"
echo "SDK root: $SDK_ROOT"

exec "$EMULATOR_BIN" \
  -avd "$AVD_NAME" \
  -read-only \
  -accel off \
  -gpu swiftshader_indirect \
  -no-snapshot-save \
  -netdelay none \
  -netspeed full
