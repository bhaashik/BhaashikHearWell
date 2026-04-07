# Testing Guide

This document is the high-level test strategy for the current prototype.

If you want procedural instructions, start with:

- `docs/how-to-test-in-android-studio.md`
- `docs/how-to-test-on-smartphone.md`

## Test Modes

There are two meaningful test categories right now:

1. workflow testing
2. route / hardware testing

## Workflow Testing

Workflow testing can be done in:

- Android emulator
- physical device

Current default emulator target:

- `Pixel_2`

Recommended checks:

1. launch the app
2. verify onboarding or seeded demo behavior
3. open profile
4. run self-test or manual audiogram
5. review and save results
6. inspect history
7. open clinician report
8. export plain text, CSV, and JSON
9. promote a historical result back to active

For the current prototype, also verify:

1. the self-test now walks through `250 Hz`, `500 Hz`, `1 kHz`, `2 kHz`, `4 kHz`, and `6 kHz` for both ears
2. manual audiogram entry exposes the same 6 bands
3. saved results report schema `v2`
4. engine summaries show a `6-band EQ -> WDRC -> limiter` chain

## Emulator Testing

Purpose:

- UI verification
- state-flow verification
- navigation/regression checks

Not suitable for:

- true audio validation
- true route validation
- real latency measurement

Expected emulator behavior:

- seeded `Emulator Demo` profile on first launch
- emulator banner visible on dashboard and profile
- fake engine backend
- simulated route and validation state
- 6-band self-test and manual-entry flows available end-to-end
- no trustworthy real latency, microphone-route, or xrun validation

Recommended emulator setup:

- prefer `Pixel_2` over `Medium_Phone_API_36.1`
- prefer launching from `./scripts/run-pixel2-emulator.sh` or the Android Studio device manager
- keep emulator audio enabled if you want to exercise self-test tone playback with headphones on the host
- treat `Pixel_2` as the default lightweight emulator baseline for this repo

## Physical Device Testing

Purpose:

- route behavior
- latency diagnostics
- validation history
- realtime engine behavior

Minimum checks:

1. verify microphone permission flow
2. test `monitor`
3. test `amplify`
4. save a route validation
5. inspect route matrix output

Current 6-band prototype checks:

1. run the guided self-test and confirm tones are generated for `250 Hz`, `500 Hz`, `1 kHz`, `2 kHz`, `4 kHz`, and `6 kHz`
2. verify the review screen shows all 6 bands with left/right thresholds and suggested band boost
3. save the result and confirm the dashboard/profile summaries still show plausible averages and boosts
4. start `monitor` and confirm the backend reports native `Oboe` rather than emulator demo mode
5. start `amplify` and inspect:
   - route label
   - latency
   - sample rate
   - frames per burst
   - xruns
   - processing summary
   - tuning summary
6. repeat on wired earphones and on the `USB DAC` path
7. confirm the app blocks or warns on routes that should not run live assist

For emulator-only self-test iteration:

1. use `Pixel_2`
2. verify tone playback is audible through the host audio path before trusting slider adjustments
3. treat emulator threshold values as scaffolding checks, not calibrated hearing measurements

## Current Reference Hardware Flow

Preferred current order:

1. `Pixel_2` emulator for workflow confidence
2. one stable Android phone with wired earphones for the first real-audio pass
3. `Samsung Galaxy S21 FE`
4. wired earphones for monitor baseline
5. `FiiO E10K` via OTG for amplify validation
6. `FiiO X5 2nd Gen` as listening reference where useful
7. `Samsung Galaxy S7` and `Samsung Galaxy Note 8` later, after the current phone baseline is stable

## What To Record During Hardware Tests

For each route:

- exact output route
- whether monitor started
- whether amplify started
- whether the 6-band fitting screen and saved summaries looked correct
- reported latency
- xruns
- subjective audio stability
- whether the app recommendation matched reality
- whether `250 Hz` feels over-boosted or muddy
- whether `6 kHz` feels too sharp or noisy

## Known Prototype Limits

- feedback suppression is not complete
- environment programs are not yet implemented
- emulator route data is synthetic
- Bluetooth live-assist behavior is intentionally conservative
- the 6-band fitting path is still a prototype and not yet hardware-calibrated
- schema `v2` results add real `250 Hz` and `6 kHz` thresholds, but older saved results may have those bands inferred from adjacent legacy data

## Related Guides

- `docs/how-to-test-in-android-studio.md`
- `docs/how-to-test-on-smartphone.md`
