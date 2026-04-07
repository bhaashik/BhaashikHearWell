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

## Current Test Rig

The app now includes a reference hardware preset for current testing with:

- `Samsung Galaxy S21 FE`
- `FiiO E10K` as the preferred `USB DAC` amplify path
- `FiiO X5 2nd Gen` as an external reference player
- `SoundMagic E11C` as the default budget wired mic earphone

When this preset is applied from the profile screen, the app defaults `monitor` to `wired`, `amplify` to `USB DAC`, and seeds new self-test / manual-audiogram drafts with wired-earphone metadata plus test-bench notes.

## Current Status

The project already includes:

- Android app scaffold with Jetpack Compose
- onboarding and persisted hearing profile
- guided self-test with comfort calibration and per-band thresholds
- 6-band threshold capture for `250 Hz`, `500 Hz`, `1 kHz`, `2 kHz`, `4 kHz`, and `6 kHz`
- self-test review, validation warnings, and retest reasons
- self-test history, history filtering and sorting, and promotion of past results
- printable clinician report and share/export flows
- CSV and JSON export as real shared files
- native `Oboe` audio engine integration with realtime diagnostics
- multiband gain, limiter, and WDRC in the native path
- shared 6-band fitting scaffold across emulator demo mode, manual audiogram entry, saved profile data, and native DSP configuration
- route validation history, matrix, and per-mode recommendations
- per-mode preferred route defaults and override behavior
- reference hardware test-rig preset for current validation work
- tone playback for self-test calibration and band checks

The largest completed milestone areas are:

- `Milestone 1`: app shell and onboarding
- `Milestone 2`: hearing profile, self-test, review, and persistence
- `Milestone 3`: reports, exports, and longitudinal result history
- `Milestone 4`: prototype realtime audio path and engine controls

The largest remaining milestone areas are:

- feedback control and more advanced DSP hardening
- listening programs and per-program tuning
- broader hardware validation across wired, DAC, Bluetooth, and LE-capable devices
- production-grade route diagnostics and validation workflows

See [docs/current-status.md](/data/projects/Bhaashik/BhaashikHearWell/docs/current-status.md) for the detailed milestone tracker and [docs/implementation-plan.md](/data/projects/Bhaashik/BhaashikHearWell/docs/implementation-plan.md) for the implementation roadmap.

## Quickstart

For the fastest path, use [docs/quickstart.md](/data/projects/Bhaashik/BhaashikHearWell/docs/quickstart.md).

- emulator: auto-seeded `Emulator Demo` profile and simulated engine path
- recommended emulator target: `Pixel_2`
- physical device: use wired or USB DAC routes for meaningful audio testing, especially for the new `250 Hz` and `6 kHz` bands

For step-by-step testing instructions, use:

- [docs/how-to-test-in-android-studio.md](/data/projects/Bhaashik/BhaashikHearWell/docs/how-to-test-in-android-studio.md)
- [docs/how-to-test-on-smartphone.md](/data/projects/Bhaashik/BhaashikHearWell/docs/how-to-test-on-smartphone.md)

## Usage Help

Operator-facing help now lives in:

- [docs/usage-help.md](/data/projects/Bhaashik/BhaashikHearWell/docs/usage-help.md)
- [docs/testing-guide.md](/data/projects/Bhaashik/BhaashikHearWell/docs/testing-guide.md)

## Project Structure

- `app/` Android application module
- `docs/product-spec.md` product scope
- `docs/system-architecture.md` high-level architecture
- `docs/implementation-plan.md` implementation roadmap based on LLM conversation logs
- `docs/quickstart.md` build and first-run guide
- `docs/usage-help.md` operator-facing usage notes
- `docs/testing-guide.md` emulator and device testing guide
- `docs/how-to-test-in-android-studio.md` step-by-step Android Studio testing guide
- `docs/how-to-test-on-smartphone.md` step-by-step smartphone testing guide
- `docs/current-status.md` completed vs remaining milestones
- `CHANGELOG.md` repo change history
- `llm-conv-logs/` source conversations used to refine implementation direction

## Local Setup

1. Open the project in Android Studio or use the Gradle wrapper.
2. Ensure `local.properties` points to a valid Android SDK.
3. Build with `./gradlew assembleDebug`.
4. Use an emulator for workflow testing or a physical device for route/audio testing.

Recommended emulator launch:

```bash
./scripts/run-pixel2-emulator.sh
```

Current validation note:

- emulator is suitable for verifying the 6-band workflow, schema `v2` saves, and UI state transitions
- `Pixel_2` is the current default emulator target because it is lighter and currently more reliable than `Medium_Phone_API_36.1`
- the easiest real-audio next step is one stable phone with wired headphones
- `Samsung Galaxy S21 FE` is the current reference phone path after that
- `Samsung Galaxy S7` and `Samsung Galaxy Note 8` are later expansion targets once the current test flow is more mature

## Documentation Maintenance Policy

These files should be updated at each meaningful commit:

- `CHANGELOG.md`
- `docs/current-status.md`
- `README.md` when the product position, roadmap, or setup changes materially
- `docs/quickstart.md` when setup or first-run behavior changes materially
- `docs/usage-help.md` when user-visible workflow changes materially
- `docs/testing-guide.md` when test strategy or supported routes change materially
- `docs/how-to-test-in-android-studio.md` when emulator workflow changes materially
- `docs/how-to-test-on-smartphone.md` when phone-test workflow changes materially

This is intended to keep the repo readable without reconstructing state from commit history alone.
