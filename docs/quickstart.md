# Quickstart

This guide is for getting the current prototype running quickly in either an Android emulator or on a physical device.

If you want detailed procedures instead of a quick setup path, use:

- `docs/how-to-test-in-android-studio.md`
- `docs/how-to-test-on-smartphone.md`

## Requirements

- Android Studio or a working Android SDK + Gradle setup
- Java configured for the project Gradle version
- Android SDK path available in `local.properties`

## Build

From the project root:

```bash
./gradlew assembleDebug
```

The debug APK is produced under:

- `app/build/outputs/apk/debug/app-debug.apk`

## Fastest Test Path

### Option 1: Android Emulator

This is the easiest way to inspect the current product flow.

Default emulator target:

- `Pixel_2`

Recommended launch path:

```bash
./scripts/run-pixel2-emulator.sh
```

Why `Pixel_2`:

- lighter than the current `Medium_Phone_API_36.1` AVD
- more reliable on this machine when running without hardware acceleration
- better current default for workflow testing and emulator-side self-test iteration

1. Start the `Pixel_2` AVD with the script above or from the Android Studio device manager.
2. Install and run the debug build.
3. The app should detect the emulator automatically.
4. On first launch, it will seed an `Emulator Demo` profile.
5. The app will use the fake audio engine instead of the native realtime path.
6. Use the `Emulator demo mode` banner to reset demo data if needed.

What works well in the emulator:

- dashboard and profile flows
- hearing-profile and self-test UI
- 6-band self-test step flow for `250 Hz`, `500 Hz`, `1 kHz`, `2 kHz`, `4 kHz`, and `6 kHz`
- route-validation UI
- report generation
- export/share flow logic
- history, review, and promotion flows

What is simulated in the emulator:

- low-latency audio engine behavior
- route diagnostics
- monitor / amplify runtime states

Important note for self-test with headphones:

- use the GUI `Pixel_2` emulator, not a headless `-no-window -no-audio` launch
- headphone-based tone audibility checks depend on host audio routing, so treat emulator self-test as workflow validation first and hearing-threshold validation second

### Option 2: Physical Android Device

Use a physical device for route and audio-path testing.

1. Install the debug build.
2. Grant microphone permission when prompted.
3. Prefer wired earphones or a USB DAC route for realtime tests.
4. Use the profile screen to apply the Fiio/Galaxy reference test rig if relevant.
5. Save route validations after testing each hardware path.

Recommended order:

1. `Pixel_2` for fast workflow checks
2. one stable Android phone with wired headphones
3. `Samsung Galaxy S21 FE`
4. `Samsung Galaxy S7` and `Samsung Galaxy Note 8` later

## Recommended Current Test Hardware

The current reference hardware preset is built around:

- `Samsung Galaxy S21 FE`
- `FiiO E10K`
- `FiiO X5 2nd Gen`
- `SoundMagic E11C`

The preset currently assumes:

- `monitor` prefers a wired route
- `amplify` prefers a `USB DAC` route

## Current Rough Prototype Checklist

Use this short checklist after installing the app:

1. Open the dashboard.
2. Open the profile.
3. Verify the current summary card and route state.
4. Start `monitor`.
5. Start `amplify`.
6. Open self-test review/history/report screens.
7. Export plain text, CSV, or JSON.
8. If on emulator, reset the demo profile and repeat.

## Troubleshooting

### Build succeeds but app uses simulated audio

That is expected in the emulator. The app intentionally falls back to demo mode there.

### Native audio starts but route policy blocks amplify

Move to a wired or USB DAC route and retry. This is expected behavior on blocked routes such as classic Bluetooth.

### I want to re-run the preset / demo setup

- Emulator: use `Reset demo data`
- Physical device: re-apply the hardware preset from the profile screen
