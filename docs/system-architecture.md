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

## Key engineering constraints

- End-to-end latency should stay low enough for conversational use.
- The baseline path must run on mid-range Android devices.
- The app must fail safe if permissions, earphones, or calibration assumptions are missing.
- User-entered values need bounds checking to avoid dangerous amplification.

## Initial code structure

- `app/src/main/java/.../MainActivity.kt`: entry point and scaffold UI.
- `ui/theme/*`: initial visual system for Compose.
- `docs/product-spec.md`: product definition.
- `docs/system-architecture.md`: engineering direction for the signal pipeline.

## Next implementation milestones

1. Add onboarding and permission flow.
2. Add hearing profile data model and local persistence.
3. Introduce a fake audio-engine interface with testable states.
4. Implement guided hearing self-test screens.
5. Replace placeholder dashboard cards with real feature navigation.

