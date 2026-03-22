# Implementation Plan

This plan is based on the design direction captured in:

- `llm-conv-logs/claude-affordable_ai_hearing_aid_design-22-03-2026.md`
- `llm-conv-logs/gemini-conv-22-03-2026.MD`

It is written against the current state of this repo, which already includes:

- onboarding and profile persistence
- guided self-test and retest history
- a basic Android audio path using `AudioRecord` / `AudioTrack`
- report and export flows

## Planning assumptions

1. The product is a low-cost backup or assistive listening tool, not a medical device.
2. The first serious release should target wired earphones or USB DACs.
3. Bluetooth should be treated by route type and use case:
   - classic Bluetooth is not acceptable for primary live microphone monitoring
   - Bluetooth is valid for calls and media
   - `LE Audio` is a serious future path and may support broader live use on validated hardware
4. Speech intelligibility and safe output matter more than raw loudness.
5. Android is the primary platform, and the realtime engine should move to native code.

## What The Conversation Logs Add

The two conversations converge on a few implementation priorities:

- latency is the core technical constraint, with a practical target below roughly `15-20 ms` and a hard warning threshold above that
- the app should move from Java/Kotlin audio plumbing to an `Oboe`-based native engine
- the first useful DSP stack is:
  - multiband audiogram-derived gain
  - WDRC compression
  - limiter / output safety
  - basic feedback mitigation
- hardware strategy should be wired-first:
  - phone as processor
  - low-cost USB-C DAC optional
  - wired IEM / earphone preferred
- Bluetooth remains part of the product, but in a route-aware way:
  - calls and media are valid Bluetooth targets
  - live assist over Bluetooth should depend on measured route latency
  - `LE Audio` should be treated as a dedicated validation track, not ignored
- advanced ML features are valuable, but they belong after the realtime path is reliable

## Gaps Between Current App And Target System

The current app is strongest in fitting workflow and reporting. The main missing pieces are:

1. A low-latency native audio engine.
2. A real DSP chain that uses per-band thresholds directly.
3. Manual audiogram entry and fitting-formula logic.
4. Device-routing and hardware validation for wired accessories.
5. Environment programs and configurable processing modes.
6. Safety gates around calibration, gain, and output limiting.
7. Route-aware Bluetooth policy for calls, media, and possible `LE Audio` live assist.

## Delivery Plan

### Phase 1: Realtime Audio Foundation

Goal: replace the current prototype audio path with a production-feasible low-latency engine.

Scope:

- add Android NDK support and introduce a native audio module
- integrate `Oboe` for low-latency input/output
- keep the current Kotlin `AudioEngine` interface, but move the core processing path behind JNI
- expose runtime diagnostics:
  - input device
  - output device
  - sample rate
  - frames per burst
  - estimated latency
  - underrun / xrun count
- prefer wired headset / USB DAC routes when available
- apply route policy:
  - allow full live assist on wired / validated low-latency routes
  - allow Bluetooth for calls and media
  - warn or limit live assist on high-latency routes

Acceptance criteria:

- live monitoring works through wired output on a physical Android device
- measured latency is tracked in-app
- engine failure states are explicit and recoverable
- route policy is visible in the UI and distinguishes wired, classic Bluetooth, and `LE Audio`

### Phase 2: Baseline DSP Stack

Goal: move from simple gain-based amplification to a hearing-aid-style baseline processing chain.

Scope:

- implement a multiband filter bank aligned to hearing test / audiogram bands
- derive per-band insertion gain from saved thresholds
- add per-band or grouped WDRC
- add a brick-wall limiter and comfort ceiling
- add input AGC only if it does not destabilize compression behavior
- add a basic feedback-risk guard:
  - notch / adaptive attenuation in unstable bands
  - emergency gain rollback on howl conditions

Recommended processing order:

1. input conditioning
2. band split
3. audiogram-derived gain
4. WDRC
5. optional noise reduction
6. limiter
7. output

Acceptance criteria:

- user profile thresholds audibly change output per band
- loud sounds are constrained safely
- the DSP path remains stable on mid-range Android hardware

### Phase 3: Fitting And Calibration

Goal: make the hearing profile clinically more usable than the current self-test-only path.

Scope:

- add manual audiogram entry for standard frequencies:
  - `250 Hz`
  - `500 Hz`
  - `1 kHz`
  - `2 kHz`
  - `4 kHz`
  - `6 kHz`
  - `8 kHz`
- keep self-test as a backup / emergency fitting path
- add a fitting strategy layer:
  - initial simple prescriptive gain mapping
  - architecture ready for later `NAL-NL2`-style fitting
- separate:
  - hearing threshold data
  - comfort calibration
  - transducer metadata
  - session quality metadata
- add clinician-facing import/export schemas that distinguish:
  - self-test estimate
  - manual entry
  - clinician-provided thresholds

Acceptance criteria:

- a user can choose manual audiogram entry instead of the self-test
- the DSP engine can use either source without code branching spread across the UI
- exports clearly describe data origin and confidence

### Phase 4: Program Architecture

Goal: provide useful listening modes before adding heavy ML features.

Scope:

- introduce named programs:
  - `Conversation`
  - `Quiet`
  - `Street`
  - `TV`
  - `Music`
- each program should have its own:
  - gain offsets
  - noise reduction strength
  - speech focus bias
  - compression tuning
- support Basic / Advanced / Expert editing against the same underlying program model
- add quick switching and last-used program persistence

Acceptance criteria:

- changing programs changes real DSP behavior, not just UI labels
- users can save and reuse preferred listening setups

### Phase 5: Noise Reduction And Environment Awareness

Goal: improve speech usability without destabilizing the realtime core.

Scope:

- add a classical low-cost noise reduction path first:
  - spectral subtraction or Wiener-style suppression
- add optional lightweight environment classification for preset suggestion
- only after baseline stability:
  - evaluate RNNoise or similar mobile-feasible suppression

Important constraint:

- do not put large ML inference directly on the critical low-latency path until CPU, thermals, and latency are measured on target devices

Acceptance criteria:

- noise reduction can be enabled per program
- environment suggestions are advisory first, automatic later

### Phase 6: Speech Intelligence Features

Goal: add differentiators after the assistive listening core is dependable.

Scope:

- real-time captions as a separate subsystem from live amplification
- language selection with emphasis on Indian-language usability
- later exploration:
  - speaker focus
  - code-switch-aware captioning
  - language-aware speech enhancement

Important constraint:

- captions must not compromise the live monitor path

### Phase 7: Hardware Validation Matrix

Goal: validate the app against the low-fiddle hardware approach recommended in the logs.

Test matrix:

- phone internal mic + wired earphones
- TRRS wired headset mic
- USB-C DAC + wired earphones
- USB-C DAC + external mic, if supported
- classic Bluetooth headset for calls and media behavior
- `LE Audio` device, if available

For each combination, record:

- route detection
- round-trip latency
- noise floor
- max clean output
- whether microphone routing is correct
- whether the self-test and report flow remain valid
- whether route policy matches actual device behavior

## Bluetooth Implementation Track

Bluetooth should not be treated as a single yes/no feature.

### Track A: Calls And Media

Scope:

- support Bluetooth output for calls and media playback
- preserve exports, reports, and non-live playback features regardless of route
- expose clear route labels in the UI

### Track B: Live Assist Over Bluetooth

Scope:

- detect route capabilities
- measure effective latency where possible
- keep classic Bluetooth as restricted or warning-only for live assist
- enable broader live-assist behavior only on validated `LE Audio` paths

Acceptance criteria:

- the app does not pretend all Bluetooth routes are suitable for live assist
- users can still use Bluetooth for calls and media even if live assist stays wired-first

## Execution Order For This Repo

The most practical order is:

1. native audio foundation
2. baseline DSP chain
3. manual audiogram entry and fitting-source unification
4. program architecture
5. hardware validation
6. noise reduction and environment features
7. captions and advanced intelligence

## Immediate Next 4 Implementation Sprints

### Sprint 1

- add NDK + JNI scaffolding
- integrate `Oboe`
- mirror current engine controls through the native layer
- add engine diagnostics screen content

### Sprint 2

- implement multiband gain and limiter
- connect saved threshold bands to DSP parameters
- add safe gain clamps per transducer type

### Sprint 3

- add manual audiogram entry UI and persistence
- create a unified fitting model for self-test vs manual audiogram
- update reports / exports to reflect fitting source clearly

### Sprint 4

- add program presets and per-program parameters
- implement classical noise reduction as an optional module
- test against at least one wired headset and one USB DAC

## Explicit Non-Goals For The First Serious Release

- full Bluetooth live hearing-aid mode over classic Bluetooth
- automatic medical diagnosis
- cloud-dependent realtime enhancement
- plugin loading or Python-based DSP in the user path

## Repo Impact

Expected new code areas:

- `app/src/main/cpp/` for Oboe and DSP
- a JNI bridge layer for engine control and metrics
- fitting-domain models separating threshold source from derived gain
- new UI flows for manual audiogram entry and program editing
- test harnesses for engine diagnostics and hardware validation logs
