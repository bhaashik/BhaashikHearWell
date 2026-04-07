# How To Test On A Smartphone

This guide is for moving beyond emulator workflow checks into more realistic audio and route validation.

Current practical test order:

1. `Pixel_2` emulator for fast workflow checks
2. one stable Android phone with wired headphones
3. `Samsung Galaxy S21 FE`
4. later hardware expansion:
   - `Samsung Galaxy S7`
   - `Samsung Galaxy Note 8`

Use a smartphone when you need:

- real microphone permission behavior
- actual route detection
- meaningful `monitor` and `amplify` checks
- real headphone listening
- early validation of the new `250 Hz` and `6 kHz` bands

## Best Current Starting Point

The easiest useful phone setup is:

- one Android phone
- wired headphones with microphone if possible
- optional OTG + USB DAC later

Why this order:

- it is simpler than testing a DAC first
- it reduces moving parts
- it is enough to validate whether self-test and native audio are usable outside the emulator

## Before You Start

1. Build the debug APK:

```bash
./gradlew assembleDebug
```

2. On the phone, enable Developer options.
3. Enable USB debugging.
4. Connect the phone by USB.
5. Accept the RSA debugging prompt on the phone.
6. Verify the device is visible:

```bash
adb devices -l
```

7. Connect wired headphones before route-sensitive testing.

## Step-By-Step: Install And Launch On A Phone

1. Connect the phone over USB.
2. Confirm it appears in `adb devices -l`.
3. Install the app:

```bash
adb install -r app/build/outputs/apk/debug/app-debug.apk
```

4. Launch the app:

```bash
adb shell am start -n org.bhaashik.hearwell/.MainActivity
```

5. Grant microphone permission when prompted.
6. Confirm the dashboard loads.

## Step-By-Step: First Phone Test Pass

Run this exact order first:

1. Open the app.
2. Confirm the phone is not in emulator demo mode.
3. Open the profile screen.
4. Check the current hearing-profile summary.
5. Return to the dashboard.
6. Run the guided self-test.
7. Verify all 6 bands appear for both ears:
   - `250 Hz`
   - `500 Hz`
   - `1 kHz`
   - `2 kHz`
   - `4 kHz`
   - `6 kHz`
8. Save the result.
9. Open the saved summary and confirm all bands display correctly.
10. Start `monitor`.
11. Confirm the engine reports the native path rather than emulator demo mode.
12. Start `amplify`.
13. Check route label, latency, sample rate, frames per burst, xruns, and processing summary.

## Step-By-Step: Wired Headphone Validation

This is the first meaningful real-audio path.

1. Connect wired headphones.
2. Confirm Android routes media audio to the headphones.
3. Launch the app.
4. Run self-test again if you need a fresh baseline.
5. Start `monitor`.
6. Listen for obvious instability, clipping, or route mismatch.
7. Start `amplify`.
8. Record:
   - whether startup succeeds
   - whether the sound is stable
   - whether latency feels acceptable
   - whether `250 Hz` sounds muddy or over-boosted
   - whether `6 kHz` sounds harsh, noisy, or over-bright
9. Save route validation notes in the app if available in the current flow.

## Step-By-Step: USB DAC Validation

Do this only after wired headphone testing is stable.

1. Connect the phone to the DAC through OTG.
2. Connect headphones to the DAC.
3. Confirm Android routes output through the DAC.
4. Launch the app.
5. Start `monitor`.
6. Start `amplify`.
7. Record:
   - whether the route label matches the DAC
   - latency
   - xruns
   - startup reliability
   - audible quality versus the wired-phone route

## Recommended Device Progression

Use this order for the current maturity level:

1. any stable Android phone with wired headphones
2. `Samsung Galaxy S21 FE` for the current reference test-rig work
3. `Samsung Galaxy S7`
4. `Samsung Galaxy Note 8`

Reasoning:

- the `S21 FE` is the current reference target already reflected in the app preset and docs
- the older Samsung devices are useful expansion targets later, after the current flow is stable enough
- do not spread validation too early across too many devices before the base route and self-test behavior are trustworthy

## What To Record On Each Phone

For each phone and route, record:

- phone model
- Android version
- headphone or DAC used
- whether self-test completed
- whether all 6 bands were audible
- whether result saving worked
- whether `monitor` started
- whether `amplify` started
- route label shown by the app
- reported latency
- xruns
- subjective notes for `250 Hz` and `6 kHz`
- any crash, freeze, or permission issue

## Troubleshooting

### The phone does not show up in ADB

Check:

- USB debugging is enabled
- the USB cable supports data, not just charging
- the phone screen is unlocked
- the RSA debugging prompt was accepted

Then retry:

```bash
adb kill-server
adb start-server
adb devices -l
```

### `adb` says `unauthorized`

Unlock the phone and accept the RSA fingerprint prompt, then rerun:

```bash
adb devices -l
```

### The app installs but crashes or closes immediately

Capture logs:

```bash
adb logcat -d | rg "hearwell|AndroidRuntime|FATAL"
```

Then check whether the failure is:

- a permission issue
- a native audio startup issue
- a route-specific failure

### `monitor` or `amplify` is blocked

That may be valid route policy behavior. Re-test with:

- wired headphones
- USB DAC

Do not treat classic Bluetooth as a required live-assist path at this stage.

### Self-test tones are too quiet or inconsistent

Check:

- headphone insertion is complete
- phone media volume is reasonable
- the environment is quiet
- no external sound effects or EQ are interfering

If the problem persists, stop judging thresholds and just verify flow correctness until the route is better controlled.

## Online References

Official Android documentation:

- Run on a hardware device: https://developer.android.com/studio/run/device
- ADB: https://developer.android.com/guide/developing/tools/adb.html
- Wireless debugging: https://developer.android.com/studio/run/device#wireless
