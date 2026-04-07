# Usage Help

This guide explains how to use the current prototype as it exists today.

## Main Screens

### Dashboard

Use the dashboard for:

- starting `monitor`
- starting `amplify`
- opening the profile
- opening the self-test flow

The dashboard is the fastest place to check route guidance and engine state.

### Profile

Use the profile screen for:

- checking the current hearing-profile summary
- applying the Fiio/Galaxy reference test rig
- saving route validations
- reviewing current self-test results
- opening historical results and reports
- setting preferred monitor and amplify routes

### Self-Test

The current self-test flow includes:

- comfort calibration
- left/right per-band threshold capture
- speech-focus capture
- review before save

The review step also supports:

- metadata editing
- quality checklist confirmation
- warning review
- retest-reason entry

### Manual Audiogram

Use the manual audiogram path when:

- you already have threshold estimates
- you want to enter data without running the guided tone flow
- you want to mark the result as manual or audiologist-provided

### Reports And Exports

The app currently supports:

- readable summary text
- printable clinician-style report view
- CSV export
- JSON export

## Engine Modes

### Monitor

`Monitor` is the lower-risk preview mode. It is intended to let the user inspect the current route and listening state with less aggressive behavior.

### Amplify

`Amplify` uses the saved hearing profile and DSP path. It is the route-sensitive mode and is more tightly gated by route policy and preferred-route logic.

## Route Guidance

The app currently treats routes differently:

- wired / USB routes are preferred for realtime use
- classic Bluetooth is generally restricted to calls/media behavior
- `LE Audio` is treated as a future validation track, not a blanket approval
- emulator uses a simulated demo route

## Route Validation

Route validation records:

- route label and class
- route recommendation
- latency
- sample rate
- burst size
- xruns
- operator note

Use the route-validation matrix to compare route classes and choose preferred defaults.

## History And Retests

The app stores:

- the active result
- historical results
- route validations

Retests can be run when:

- the current session had low confidence
- hearing may have changed
- hardware changed
- periodic validation is needed

## Emulator Notes

When running in an Android emulator:

- the app uses demo data
- engine state is simulated
- audio route behavior is simulated
- the emulator banner can reset the demo state

This mode is intended for UI and workflow testing, not audio validation.

## Recommended Test Order

Use the prototype in this order:

1. `Pixel_2` emulator for fast workflow checks
2. one stable Android phone with wired headphones
3. `Samsung Galaxy S21 FE` for the current reference hardware path
4. `Samsung Galaxy S7` and `Samsung Galaxy Note 8` later

For hands-on procedures, see:

- `docs/how-to-test-in-android-studio.md`
- `docs/how-to-test-on-smartphone.md`
