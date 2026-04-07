# Implementation Plan

This plan is based on the design direction captured in:

- `llm-conv-logs/claude-affordable_ai_hearing_aid_design-22-03-2026.md`
- `llm-conv-logs/gemini-conv-22-03-2026.MD`

It is written against the current state of this repo, which already includes:

- onboarding and profile persistence
- guided self-test and retest history
- a basic Android audio path using `AudioRecord` / `AudioTrack`
- report and export flows

It is also updated to reflect the current intended hardware model:

- `phone` as the compute host and app platform
- `Maono AU-103` collar mic as the first external microphone path
- `wired headphones` as the default low-latency listening output
- `FiiO X5 2nd Gen` as the preferred battery-powered external audio interface path
- `FiiO E10K` as a secondary digital DAC path that remains useful on desktop and some powered USB cases, but is not the primary mobile target
- `phone-only` mode as a fallback backup path, not the primary design center
- alternate wired mic or wired earphone paths must remain valid fallbacks if `Maono AU-103` is unsupported on a target phone

## Planning assumptions

1. The product is a low-cost backup or assistive listening tool, not a medical device.
2. The first serious release should target `phone + external wired mic + wired headphones + external DAC/interface`.
3. Bluetooth should be treated by route type and use case:
   - classic Bluetooth is not acceptable for primary live microphone monitoring
   - Bluetooth is valid for calls and media
   - `LE Audio` is a serious future path and may support broader live use on validated hardware
4. Speech intelligibility and safe output matter more than raw loudness.
5. Android is the primary platform, and the realtime engine should move to native code.
6. The app must support a simpler `phone-only` fallback mode, but that mode should not weaken the primary low-latency wired design.
7. Hardware assumptions must be explicit in the product model:
   - microphone path
   - output path
   - DAC/interface path
   - transducer type
   - power constraints
8. The project needs AI/DSP models that serve roughly the same functional role as hearing-aid processing, even though they will run on phone hardware rather than dedicated hearing-aid chips.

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

## DSP And AI Position

The target is hearing-aid-like usefulness, not just louder audio.

The stack should evolve in layers:

1. deterministic DSP baseline
   - multiband gain
   - WDRC
   - limiter
   - feedback-risk control
2. hearing-aid-like speech and noise optimization
   - low-cost classical noise reduction first
   - mobile-feasible speech enhancement later
3. optional AI-assisted features
   - environment classification
   - model-assisted speech/noise separation where latency and thermals permit

Important constraints:

- we do not know the proprietary models used in commercial hearing aids
- dedicated hearing aids rely on specialized DSP/neural silicon in a very small form factor
- this project compensates by using the phone as the compute engine and distributing the physical audio path across separate components
- any AI model must respect real-time latency, thermal, and battery limits on the phone

## Default Hardware Flow

The default target flow is now:

1. `Maono AU-103` captures speech or ambient sound close to the user.
2. The `phone` runs the app, model, DSP chain, fitting logic, route policy, and UI.
3. The processed signal is sent out over a low-latency wired path.
4. `wired headphones` deliver the output to the user.
5. `FiiO X5 2nd Gen` is the first preferred external audio interface path for serious testing because it is portable, battery-backed, and more suitable than a USB-power-hungry desktop DAC for a mobile backup-hearing-aid setup.

If that exact mic path is not viable on a target phone, move immediately to another supported wired mic or wired earphone path and continue validation.

Fallback path:

1. phone internal mic
2. phone internal audio path or direct wired headset path
3. no external DAC/interface

That fallback is important, but it is not the reference path for tuning or acceptance.

## Core Product Requirement

The product should become useful as a `backup hearing aid` in two modes:

1. `Primary mode`
   - phone
   - external wired mic
   - external audio interface / DAC path
   - wired headphones
2. `Fallback mode`
   - phone only
   - simplest possible setup for emergency use

The primary mode should get engineering priority because it is the path most likely to provide acceptable latency, signal quality, and usable gain control.

## Gaps Between Current App And Target System

The current app is strongest in fitting workflow and reporting. The main missing pieces are:

1. A low-latency native audio engine.
2. A real DSP chain that uses per-band thresholds directly.
3. True separation of input routing, output routing, and external-interface assumptions.
4. Manual audiogram entry and fitting-formula logic.
5. Device-routing and hardware validation for the actual default wired stack.
6. Environment programs and configurable processing modes.
7. Safety gates around calibration, gain, and output limiting.
8. Route-aware Bluetooth policy for calls, media, and possible `LE Audio` live assist.
9. Hardware-profile support for named real-world rigs instead of generic route labels alone.
10. A staged AI/DSP roadmap that can improve speech usefulness without violating realtime constraints.

## Delivery Plan

### Phase 1: Hardware Model And Route Architecture

Goal: make the app explicitly model the real default hardware path instead of treating everything as generic route classes.

Scope:

- add first-class hardware-profile support for:
  - external microphone
  - output transducer
  - DAC/interface
  - phone host
- update the current preset system to represent the new default rig:
  - `Maono AU-103`
  - `FiiO X5 2nd Gen`
  - wired headphones
  - phone host
- separate route state into:
  - input route
  - output route
  - processing mode
  - preferred validation rig
- capture whether the app is using:
  - phone internal mic
  - wired/TRRS mic
  - USB audio input
  - built-in speaker
  - wired headphones
  - USB DAC/interface
- expand route diagnostics UI to show:
  - input device label
  - output device label
  - route class
  - whether the route matches the current validation rig

Acceptance criteria:

- a saved profile can explicitly say which hardware rig it was tuned on
- the app can distinguish input route from output route in UI and validation records
- the operator can tell whether the current hardware actually matches the intended default rig

### Phase 2: Realtime Audio Foundation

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
- prefer the declared validation rig when present
- support the following target route pairs:
  - phone internal mic -> wired headphones
  - external mic -> wired headphones
  - external mic -> USB/interface output
  - phone internal mic -> USB/interface output
- apply route policy:
  - allow full live assist on wired / validated low-latency routes
  - allow Bluetooth for calls and media
  - warn or limit live assist on high-latency routes
- detect and surface cases where Android collapses the requested hardware flow into a different actual route
- allow rig-level fallback when a preferred mic model is unsupported but another wired path is usable

Important note:

- Android may not always expose `Maono AU-103` or `FiiO X5 2nd Gen` in the exact way their physical role suggests.
- We need to engineer for the route Android actually grants, not only the route we want.

Acceptance criteria:

- live monitoring works through the first validated primary rig on a physical Android device
- measured latency is tracked in-app
- engine failure states are explicit and recoverable
- route policy is visible in the UI and distinguishes input and output realities

### Phase 3: Primary Rig Validation

Goal: get the `backup hearing aid` path working credibly on the intended default hardware stack.

Scope:

- validate the first serious target path:
  - phone host
  - `Maono AU-103`
  - wired headphones
  - `FiiO X5 2nd Gen` where feasible as the preferred portable interface path
- define route-specific acceptance criteria for:
  - startup reliability
  - microphone capture stability
  - output stability
  - subjective latency
  - xrun behavior
  - outer-band plausibility at `250 Hz` and `6 kHz`
- document which physical combinations are:
  - fully supported
  - partially supported
  - unsupported
  - supported only in fallback mode
- compare the default rig against:
  - phone-only fallback
  - phone + wired headphones only
  - phone + `FiiO E10K` in externally powered situations

Acceptance criteria:

- at least one real mobile rig is good enough for repeated self-testing and live assist
- the fallback phone-only path is usable enough for emergency backup
- the docs clearly state what works today and what still needs validation

### Phase 4: Baseline DSP Stack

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
- keep the architecture open for later AI-assisted speech/noise models without forcing them into the critical path prematurely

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
- the DSP path remains stable on the validated primary rig
- the DSP path remains acceptable on the fallback phone-only path

### Phase 5: Fitting And Calibration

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
- add rig-aware fitting metadata:
  - which mic was used
  - which output transducer was used
  - whether an external DAC/interface was used
  - whether the result came from primary or fallback mode

Acceptance criteria:

- a user can choose manual audiogram entry instead of the self-test
- the DSP engine can use either source without code branching spread across the UI
- exports clearly describe data origin, hardware rig, and confidence

### Phase 6: Program Architecture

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

### Phase 7: Safety And Reliability Hardening

Goal: make the app safe and dependable enough for repeated real use as a backup path.

Scope:

- add feedback-risk mitigation tuned for wired headphones and external mic use
- add route-specific gain caps
- add session safety warnings for:
  - unstable route
  - high output level
  - repeated xruns
  - suspected feedback conditions
- add a fast fallback mode switch when the primary rig is unavailable
- improve operator diagnostics for:
  - mic missing
  - DAC missing
  - wrong route
  - blocked live assist

Acceptance criteria:

- the user can tell why a route is unusable
- the app fails safe instead of silently misrouting
- the fallback mode is obvious and intentional

### Phase 8: Noise Reduction And Environment Awareness

Goal: improve speech usability without destabilizing the realtime core.

Scope:

- add a classical low-cost noise reduction path first:
  - spectral subtraction or Wiener-style suppression
- add optional lightweight environment classification for preset suggestion
- only after baseline stability:
  - evaluate RNNoise or similar mobile-feasible suppression

Important constraint:

- do not put large ML inference directly on the critical low-latency path until CPU, thermals, and latency are measured on target devices
- any model that behaves like hearing-aid speech optimization must earn its place by measured benefit on the validated primary rig

Acceptance criteria:

- noise reduction can be enabled per program
- environment suggestions are advisory first, automatic later

### Phase 9: Speech Intelligence Features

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

### Phase 10: Hardware Validation Matrix

Goal: validate the app against the low-fiddle hardware approach recommended in the logs.

Test matrix:

- phone internal mic + wired headphones
- external wired mic + wired headphones
- external wired mic + portable external interface path
- external wired mic + secondary USB DAC path where feasible
- phone internal mic + portable external interface path
- classic Bluetooth headset for calls and media behavior
- `LE Audio` device, if available

For each combination, record:

- route detection
- input route detection
- output route detection
- round-trip latency
- noise floor
- max clean output
- whether microphone routing is correct
- whether the actual route matches the intended rig
- whether the self-test and report flow remain valid
- whether route policy matches actual device behavior

Validation order:

1. emulator workflow confidence on `Pixel_2`
2. phone-only fallback
3. phone + wired headphones
4. phone + `Maono AU-103` + wired headphones
5. phone + `Maono AU-103` + preferred portable interface path
6. phone + `FiiO E10K` only where power and USB behavior make it realistic
7. later expansion to `Galaxy S7`, `Note 8`, `S21 FE`, and future supported devices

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

1. hardware model and route architecture
2. native audio foundation
3. primary-rig validation
4. baseline DSP chain hardening
5. fitting metadata and calibration hardening
6. program architecture
7. safety and reliability hardening
8. hardware validation expansion
9. noise reduction and environment features
10. captions and advanced intelligence

## Immediate Next 4 Implementation Sprints

### Sprint 1: Replace Stale Presets And Hardware Assumptions

Scope:

- replace the current Galaxy/FiiO/SoundMagic preset and doc assumptions with the actual default hardware flow
- add named models for:
  - `Maono AU-103`
  - `FiiO X5 2nd Gen`
  - `FiiO E10K`
- define primary mode versus fallback mode in the profile model and docs
- update route-validation records to distinguish input and output

Deliverables:

- updated data model
- updated preset labels and docs
- updated validation UI copy

### Sprint 2: Input/Output Route Detection And Diagnostics

Scope:

- surface input device labels alongside output labels
- improve Android route classification for USB, wired, and mixed paths
- log the actual route granted by Android at engine start
- show mismatches between intended rig and actual route

Deliverables:

- richer audio diagnostics model
- updated engine status card
- saved route validations with separate input/output data

### Sprint 3: First Real Primary-Rig Bring-Up

Scope:

- bring up the real default flow on one phone
- test:
  - phone-only fallback
  - phone + wired headphones
  - phone + `Maono AU-103`
  - phone + preferred external interface path
- define pass/fail acceptance for usable backup-hearing-aid behavior

Deliverables:

- first validated real-hardware matrix
- documented blockers
- route-policy refinements from observed behavior

### Sprint 4: Safety And Usability Pass

Scope:

- add clearer route warnings
- add stronger fallback behavior when the preferred rig is unavailable
- retune `250 Hz` and `6 kHz` if early real-hardware testing shows obvious problems
- tighten self-test wording for real operator use

Deliverables:

- safer live-assist behavior
- clearer test workflow
- updated validation guides and current-status docs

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
