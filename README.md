# BhaashikHearWell

BhaashikHearWell is an Android app for low-cost hearing assistance. The product direction is a phone-based backup or assistive listening tool that works best with wired earphones and low-cost USB DAC accessories, while keeping room for Bluetooth support where it is appropriate.

## Product Position

- low-cost backup or assistive listening tool
- not a medical diagnosis product
- speech-first and safety-first
- Android-first
- offline-first for core fitting and listening flows

## Bluetooth Position

Bluetooth support is split by use case:

- `Live environmental hearing assistance`: wired-first, because latency is still the main constraint
- `Calls and media`: supported target
- `Bluetooth LE Audio`: valid future path for general use and possibly live assist on validated hardware

Practical policy:

- wired headset / USB DAC route: full live assist mode
- classic Bluetooth route: calls and media support, but live assist should be limited or warned
- LE Audio route: enable according to measured latency and device validation

## Current Status

The project already includes:

- Android app scaffold with Jetpack Compose
- onboarding and persisted hearing profile
- guided self-test with comfort calibration and per-band thresholds
- self-test review, validation warnings, and retest reasons
- self-test history, history filtering and sorting, and promotion of past results
- printable clinician report and share/export flows
- CSV and JSON export as real shared files
- a prototype Android audio engine using `AudioRecord` and `AudioTrack`
- tone playback for self-test calibration and band checks

The largest completed milestone areas are:

- `Milestone 1`: app shell and onboarding
- `Milestone 2`: hearing profile, self-test, review, and persistence
- `Milestone 3`: reports, exports, and longitudinal result history
- `Milestone 4`: prototype realtime audio path and engine controls

The largest remaining milestone areas are:

- native low-latency audio engine with `Oboe`
- real DSP chain with multiband gain, WDRC, limiter, and feedback control
- manual audiogram entry and unified fitting model
- environment programs and route-aware processing
- hardware validation across wired, DAC, and LE-capable devices

See [docs/current-status.md](/data/projects/Bhaashik/BhaashikHearWell/docs/current-status.md) for the detailed milestone tracker and [docs/implementation-plan.md](/data/projects/Bhaashik/BhaashikHearWell/docs/implementation-plan.md) for the implementation roadmap.

## Project Structure

- `app/` Android application module
- `docs/product-spec.md` product scope
- `docs/system-architecture.md` high-level architecture
- `docs/implementation-plan.md` implementation roadmap based on LLM conversation logs
- `docs/current-status.md` completed vs remaining milestones
- `CHANGELOG.md` repo change history
- `llm-conv-logs/` source conversations used to refine implementation direction

## Local Setup

1. Open the project in Android Studio or use the Gradle wrapper.
2. Ensure `local.properties` points to a valid Android SDK.
3. Build with `./gradlew assembleDebug`.
4. Run on a physical Android device for audio-path testing.

## Documentation Maintenance Policy

These files should be updated at each meaningful commit:

- `CHANGELOG.md`
- `docs/current-status.md`
- `README.md` when the product position, roadmap, or setup changes materially

This is intended to keep the repo readable without reconstructing state from commit history alone.
