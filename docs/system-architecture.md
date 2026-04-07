# System Architecture

## High-level modules

### 1. App shell

- Handles onboarding, permissions, settings, and profile management.
- Exposes simple, advanced, and expert configuration layers.

### 2. Hearing assessment

- Produces a pseudo-audiogram from calibrated or semi-calibrated tone playback.
- Supports clinician-entered thresholds as an alternative input path.

### 3. Realtime audio engine

- Captures microphone audio.
- Applies gain shaping, compression, noise reduction, and output safety limits.
- Routes processed audio to earphones with latency as low as practical.
- Must distinguish input route and output route explicitly, rather than treating the audio path as a single route label.

### 4. Speech optimization layer

- Prioritizes speech-band enhancement.
- Can later incorporate language-aware tuning for Hindi and other Indian languages.
- Must degrade gracefully when no ML model is available.

### 5. Data and telemetry

- Stores user hearing profiles, program presets, and fitting history locally.
- Collects explicit feedback signals for future model improvement only with consent.

## Proposed signal path

1. Capture microphone input.
2. Estimate input level and environment class.
3. Apply pre-emphasis and adaptive filtering.
4. Run band-split gain and compression derived from user profile.
5. Apply optional speech enhancement.
6. Enforce output limiter and comfort constraints.
7. Stream audio to the selected output device.

Default intended deployment path:

1. capture from external wired mic when available
2. process on phone
3. output to wired headphones through the best validated low-latency path

Fallback path:

1. capture from phone mic
2. process on phone
3. output through the simplest available local wired route

## Key engineering constraints

- End-to-end latency should stay low enough for conversational use.
- The baseline path must run on mid-range Android devices.
- The app must fail safe if permissions, earphones, or calibration assumptions are missing.
- User-entered values need bounds checking to avoid dangerous amplification.

## Current code structure

- `app/src/main/java/org/bhaashik/hearwell/MainActivity.kt`: Android entry point and permission/share wiring
- `app/src/main/java/org/bhaashik/hearwell/HearWellViewModel.kt`: state, navigation, audio control, and profile orchestration
- `app/src/main/java/org/bhaashik/hearwell/HearWellScreens.kt`: screen composition and feature routing
- `app/src/main/java/org/bhaashik/hearwell/HearWellComponents.kt`: reusable UI cards and summaries
- `app/src/main/java/org/bhaashik/hearwell/audio/*`: realtime engine, fake engine, tone player, JNI bridge
- `app/src/main/java/org/bhaashik/hearwell/data/*`: DataStore persistence
- `app/src/main/java/org/bhaashik/hearwell/model/*`: profile, result, route, and validation models
- `app/src/main/java/org/bhaashik/hearwell/selftest/*`: self-test draft and review UI

## Current architecture status

Already implemented:

- app shell and navigation
- persisted hearing profile
- self-test and manual audiogram flow
- report/export flow
- native audio engine bridge
- DSP baseline with multiband gain, WDRC, and limiter
- route validation and preferred-route policy
- emulator-safe fake-engine fallback

## Next implementation milestones

1. Model input-route and output-route hardware separately.
2. Replace stale hardware-preset assumptions with the actual default rig.
3. Improve safety behavior, especially feedback-risk mitigation.
4. Expand physical-route validation across primary wired, portable interface, fallback phone-only, and later USB DAC / Bluetooth cases.
5. Add listening programs and per-program DSP parameters.
