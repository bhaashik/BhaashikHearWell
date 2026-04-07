# How To Test In Android Studio

This guide is the easiest path for checking the current `v1.0.alpha` prototype on a development machine.

Use this guide for:

- UI and workflow testing
- self-test flow verification
- save/export/report verification
- basic tone audibility checks through the host machine

Do not use this guide as proof of real-world audio quality, latency, or medical accuracy.

## Recommended Setup

Recommended current emulator target:

- `Pixel_2`

Why:

- lighter than heavier API test AVDs on this machine
- already validated as the most reliable current emulator target in this repo
- good enough for workflow testing and early self-test iteration

## Before You Start

1. Install Android Studio.
2. Open the project root in Android Studio.
3. Confirm that `local.properties` points to a valid Android SDK.
4. Confirm the JDK used by Gradle is compatible with the project setup.
5. Open Device Manager and make sure the `Pixel_2` AVD exists.
6. Keep emulator audio enabled if you want to hear self-test tones through the host machine.

## Step-By-Step: Build And Run In Android Studio

1. Open the project in Android Studio.
2. Let Gradle sync finish completely.
3. Open Device Manager.
4. Start the `Pixel_2` emulator.
5. Wait until Android finishes booting and the launcher is responsive.
6. In the top device selector, choose `Pixel_2`.
7. Click `Run` for the app configuration.
8. Wait for the app to install and open.
9. Confirm the dashboard appears.
10. Confirm emulator-specific demo behavior is visible.

Expected current emulator behavior:

- the app detects emulator runtime
- an `Emulator Demo` profile is seeded on first launch
- the fake engine is used instead of the native realtime engine
- route state and engine state are intentionally simulated

## Step-By-Step: Basic Workflow Test

Run this sequence after the app opens:

1. Open the dashboard.
2. Open the profile screen.
3. Check that the current profile summary is visible.
4. Return to the dashboard.
5. Open the self-test flow.
6. Complete comfort calibration.
7. Confirm both ears walk through all 6 bands:
   - `250 Hz`
   - `500 Hz`
   - `1 kHz`
   - `2 kHz`
   - `4 kHz`
   - `6 kHz`
8. Complete the review step.
9. Save the result.
10. Open history and confirm the new result appears.
11. Open the clinician-style report.
12. Test summary sharing and CSV/JSON export.
13. Promote a historical result back to active if you want to verify that flow too.

## Step-By-Step: Emulator Self-Test Check With Headphones

This is the lightest way to exercise self-test audio before moving to a phone.

1. Connect headphones to the development computer.
2. Make sure the host system routes emulator audio to those headphones.
3. Start the `Pixel_2` emulator with audio enabled.
4. Launch the app.
5. Start the self-test flow.
6. Verify tones are audible at each band.
7. Do not treat threshold values as calibrated hearing measurements.
8. Use this pass only to confirm:
   - tone playback exists
   - the step flow works
   - controls feel understandable
   - the review/save path is intact

## Step-By-Step: Run From Terminal While Using Android Studio

If Android Studio is open but you want terminal control:

1. Start `Pixel_2` from Device Manager or with:

```bash
./scripts/run-pixel2-emulator.sh
```

2. Build the app:

```bash
./gradlew assembleDebug
```

3. Confirm the emulator is visible:

```bash
adb devices -l
```

4. Install the APK:

```bash
adb -s emulator-5554 install -r app/build/outputs/apk/debug/app-debug.apk
```

5. Launch the app:

```bash
adb -s emulator-5554 shell am start -n org.bhaashik.hearwell/.MainActivity
```

Adjust the serial if your emulator uses a different `emulator-xxxx` ID.

## What To Verify In Android Studio Testing

Verify these items before moving to phone testing:

- the app builds without local setup errors
- the app launches without crash
- onboarding and profile flow are usable
- the 6-band self-test completes
- results save correctly
- schema `v2` data appears correctly in summaries
- history, report, CSV, and JSON flows work
- emulator demo reset still works

## Troubleshooting

### Gradle sync fails

Check:

- `local.properties`
- Android SDK installation
- Gradle JDK selection in Android Studio

Then retry sync and build.

### The emulator script says another emulator is already running

Use:

```bash
./scripts/restart-pixel2-emulator.sh
```

Or close the existing `Pixel_2` instance first.

### The app installs but the emulator is slow or partly frozen

Try:

- using `Pixel_2` instead of heavier AVDs
- closing other emulators
- restarting the AVD
- letting Android finish boot before launching the app

If `System UI` keeps hanging, treat the session as invalid and restart the emulator.

### I do not hear tones in the self-test

Check:

- emulator audio is enabled
- host audio output is not muted
- the computer is actually routing sound to headphones
- emulator volume is up

If tones are still unreliable, move to physical-device testing.

### The app shows emulator demo mode instead of native audio

That is expected in the emulator. The emulator path is intentionally a workflow/demo backend.

## Online References

Official Android documentation:

- Android Emulator: https://developer.android.com/studio/run/emulator
- Emulator command line: https://developer.android.com/studio/run/emulator-commandline
- ADB: https://developer.android.com/guide/developing/tools/adb.html
- Run on a hardware device: https://developer.android.com/studio/run/device
