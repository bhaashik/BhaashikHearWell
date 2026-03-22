# Current Status

This file is the working milestone summary for the repo and should be updated alongside meaningful commits.

## Summary

The project is beyond the scaffold stage. The app has a usable fitting workflow, export/reporting flows, and a prototype realtime audio path. The core remaining work is in low-latency native audio, true DSP, route-aware hardware behavior, and manual audiogram support.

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

Status: `Partially completed`

Completed work:

- Android audio engine abstraction
- microphone permission integration
- `AudioRecord` / `AudioTrack` prototype engine
- live engine status and route display
- basic profile-derived amplification behavior

Remaining work:

- native low-latency engine
- route validation and route policy enforcement
- stable production-grade realtime diagnostics

## Remaining Milestones

### Milestone 5: Native Low-Latency Engine

Status: `Not started`

Remaining work:

- Android NDK integration
- `Oboe` engine
- JNI bridge from Kotlin engine interface
- latency and xrun diagnostics
- wired / USB route preference and validation

### Milestone 6: Real DSP Processing

Status: `Not started`

Remaining work:

- multiband filter bank
- audiogram-derived per-band gain
- WDRC
- limiter and comfort ceiling
- feedback-risk mitigation

### Milestone 7: Unified Fitting Model

Status: `Not started`

Remaining work:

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

Status: `Not started`

Remaining work:

- wired headset validation
- USB DAC validation
- microphone route validation
- Bluetooth calls/media validation
- LE Audio validation on supported devices

### Milestone 10: Advanced Speech Features

Status: `Not started`

Remaining work:

- captions as separate subsystem
- classical noise reduction
- optional ML noise suppression evaluation
- environment classification
- language-aware speech features

## Current Recommended Next Steps

1. Add NDK and `Oboe` scaffolding.
2. Replace the current prototype audio core with a native low-latency engine.
3. Implement a first real DSP chain with multiband gain and limiter.
4. Add manual audiogram entry and unify fitting source handling.
5. Begin hardware validation on wired and USB DAC setups.
