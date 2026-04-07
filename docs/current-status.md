# Current Status

This file is the working milestone summary for the repo and should be updated alongside meaningful commits.

## Summary

The project is beyond the scaffold stage. The app now has a usable fitting workflow, export/reporting flows, a native `Oboe`-backed realtime audio path, profile-driven DSP, route-aware policy behavior, and a reference hardware preset for current validation work.

The current prototype baseline is now a 6-band fitting and DSP scaffold using `250 Hz`, `500 Hz`, `1 kHz`, `2 kHz`, `4 kHz`, and `6 kHz`, with schema `v2` results for newly saved fittings.

The hardware plan has also shifted from generic wired testing to a clearer primary-vs-fallback model:

- primary direction: phone + external wired mic + wired headphones + validated DAC/interface path
- fallback direction: phone-only or simpler wired-headset operation

The repo now also has a maintained documentation baseline for:

- quickstart
- usage help
- testing guidance
- step-by-step Android Studio testing guide
- step-by-step smartphone testing guide
- step-by-step implementation workflow
- milestone/status tracking

## Completed Milestones

### Milestone 1: App Foundation

Status: `Completed`

Completed work:

- Android project scaffold and Gradle wrapper
- Jetpack Compose app shell
- onboarding flow
- persisted hearing profile
- permission-aware engine controls

### Milestone 2: Hearing Assessment Workflow

Status: `Completed`

Completed work:

- guided self-test flow
- comfort calibration step
- per-band left/right threshold capture
- review and edit before save
- self-test warnings and session-quality metadata
- retest reasons and retest baseline comparison

### Milestone 3: Reporting And Longitudinal Tracking

Status: `Completed`

Completed work:

- persisted latest self-test result
- bounded self-test history
- historical result detail view
- promote historical result to active
- printable-style clinician report
- plain-text summary share
- CSV and JSON structured export
- file-based sharing via `FileProvider`
- history filtering, sorting, and summary UI

### Milestone 4: Prototype Audio Path

Status: `Completed`

Completed work:

- Android audio engine abstraction
- microphone permission integration
- `AudioRecord` / `AudioTrack` prototype engine
- native `Oboe` engine and JNI bridge
- realtime diagnostics including latency, sample rate, burst size, and xruns
- route validation and route policy enforcement

## Remaining Milestones

### Milestone 5: Native Low-Latency Engine

Status: `Completed`

Completed work:

- Android NDK integration
- `Oboe` engine
- JNI bridge from Kotlin engine interface
- latency and xrun diagnostics
- wired / USB route preference and validation

### Milestone 6: Real DSP Processing

Status: `Completed`

Completed work:

- multiband audiogram-derived gain
- limiter and comfort ceiling
- broadband WDRC
- 6-band fitting-to-DSP scaffold aligned across self-test, manual entry, persistence, exports, and native processing

Remaining work:

- feedback-risk mitigation
- deeper calibration and safety validation

### Milestone 7: Unified Fitting Model

Status: `Completed`

Completed work:

- manual audiogram entry
- fitting-source abstraction for:
  - self-test
  - manual entry
  - clinician thresholds
- clearer fitting provenance in reports and exports

### Milestone 8: Listening Programs

Status: `Not started`

Remaining work:

- named listening programs
- per-program gain and compression settings
- noise-reduction strength per program
- quick switching and saved presets

### Milestone 9: Hardware Validation

Status: `Partially completed`

Completed work:

- route validation history
- route validation matrix
- per-mode route recommendations
- preferred monitor/amplify route defaults
- reference test-rig preset for Galaxy S21 FE + Fiio hardware
- emulator-safe demo flow for workflow testing
- `Pixel_2` established as the default lightweight emulator target

Remaining work:

- stable phone baseline validation with wired headphones
- on-device wired headset validation
- USB DAC validation
- microphone route validation
- Bluetooth calls/media validation
- LE Audio validation on supported devices
- hearing-aid-like DSP and AI hardening on validated mobile hardware

### Milestone 10: Advanced Speech Features

Status: `Not started`

Remaining work:

- captions as separate subsystem
- classical noise reduction
- optional ML noise suppression evaluation
- environment classification
- language-aware speech features

## Current Recommended Next Steps

1. Keep `Pixel_2` as the fastest workflow-test baseline in Android Studio.
2. Establish one stable phone baseline with wired headphones before broadening device coverage.
3. Replace stale rig assumptions with the real default direction: external wired mic + wired headphones + validated portable interface path.
4. Validate the new `250 Hz` and `6 kHz` bands on wired and DAC/interface routes and retune if needed.
5. Add richer input/output route diagnostics and rig-aware validation records.
6. Add listening programs and per-program DSP settings.
7. Strengthen safety features such as feedback-risk mitigation.
8. Expand route validation across fallback wired options, `Samsung Galaxy S21 FE`, `Samsung Galaxy S7`, `Samsung Galaxy Note 8`, Bluetooth calls/media, and later `LE Audio`.

## Documentation Baseline

The following docs now exist and should be kept current as development continues:

- `README.md`
- `CHANGELOG.md`
- `docs/current-status.md`
- `docs/quickstart.md`
- `docs/usage-help.md`
- `docs/testing-guide.md`
- `docs/how-to-test-in-android-studio.md`
- `docs/how-to-test-on-smartphone.md`
- `docs/implementation-workflow.md`
- `docs/product-spec.md`
- `docs/system-architecture.md`
- `docs/implementation-plan.md`
