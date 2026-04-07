# Implementation Workflow

This document converts the implementation plan into a step-by-step execution workflow.

Use it as the practical playbook for doing the work in the right order.

## Purpose

The goal is to build BhaashikHearWell into a useful `backup hearing aid` system in two modes:

1. `Primary mode`
   - phone
   - external wired mic when available
   - wired headphones
   - validated DAC/interface path
2. `Fallback mode`
   - phone only
   - or simpler wired-headset operation

The primary mode gets engineering priority. The fallback mode must remain available and safe.

## Working Rule

Do not broaden hardware support too early.

At each phase:

1. implement
2. verify on emulator where appropriate
3. verify on one real phone baseline
4. document what works and what failed
5. only then expand scope

## Phase 0: Freeze The Product Direction

Objective:

- remove ambiguity about what the project is trying to become

Tasks:

1. Keep the hardware direction explicit in docs and models:
   - primary mode
   - fallback mode
   - preferred mic path
   - preferred DAC/interface path
2. Keep the DSP direction explicit:
   - hearing-aid-like usefulness
   - not just louder audio
3. Keep non-goals explicit:
   - no medical diagnosis claims
   - no pretending classic Bluetooth is a live-assist route

Outputs:

- aligned repo docs
- agreed terminology for hardware rigs and modes

Done when:

- there is one clear product story across `README`, `product-spec`, `implementation-plan`, and `current-status`

## Phase 1: Replace Stale Hardware Assumptions In The Codebase

Objective:

- make the code and UI describe the real default workflow instead of older placeholder rigs

Tasks:

1. Update hardware-profile and preset models.
2. Replace stale preset labels and notes.
3. Represent:
   - phone host
   - external mic
   - output transducer
   - DAC/interface
4. Support fallback to another wired mic or wired earphone path if `Maono AU-103` is not workable.
5. Update UI copy to reflect:
   - primary mode
   - fallback mode
   - preferred rig

Outputs:

- updated preset model
- updated validation copy
- updated operator-facing hardware labels

Validation:

- app still builds
- existing profile flows still work
- no stale SoundMagic/Galaxy-specific wording remains where it is no longer correct

Move on only when:

- the codebase names the intended hardware correctly

## Phase 2: Separate Input Route And Output Route

Objective:

- stop treating audio routing as one generic route

Tasks:

1. Extend the audio state model to carry:
   - input route label
   - input route class
   - output route label
   - output route class
   - actual route vs intended rig match
2. Extend saved route-validation records to persist separate input/output details.
3. Update engine status UI to show both sides.
4. Make route warnings more precise:
   - wrong input
   - wrong output
   - unsupported combined route

Outputs:

- richer route model
- richer validation records
- UI that distinguishes capture path from playback path

Validation:

- emulator still shows simulated route data cleanly
- phone testing shows separate input and output labels where Android exposes them

Move on only when:

- the operator can tell what the phone is really using for mic and output

## Phase 3: Harden The Native Audio Foundation

Objective:

- make the real-time audio path stable enough for repeated on-device testing

Tasks:

1. Keep `Oboe` as the native engine path.
2. Improve engine diagnostics:
   - sample rate
   - frames per burst
   - estimated latency
   - xruns
   - startup failure reason
3. Detect route mismatch at engine start.
4. Improve recovery behavior when:
   - mic is missing
   - route changes
   - route is blocked
   - engine startup fails
5. Preserve emulator fake-engine behavior for workflow testing.

Outputs:

- more reliable engine startup
- clearer diagnostics
- explicit failure states

Validation:

1. Emulator:
   - app launches
   - simulated engine state still works
2. Phone:
   - app starts monitor
   - app starts amplify where route policy allows
   - diagnostics update meaningfully

Move on only when:

- at least one real phone can repeatedly start and stop the engine without ambiguous failure

## Phase 4: Establish The First Real Phone Baseline

Objective:

- get one repeatable, useful real-device testing baseline before expanding hardware

Tasks:

1. Use one stable phone first.
2. Validate in this order:
   - phone-only fallback
   - phone + wired headphones
   - phone + external wired mic if supported
   - phone + preferred DAC/interface path
3. Record what Android actually grants.
4. Decide which combinations are:
   - supported
   - partially supported
   - fallback only
   - unsupported

Outputs:

- first real validation matrix
- known-good baseline route
- known-bad route list

Validation:

- self-test works
- results save
- monitor starts where expected
- amplify starts where expected
- route diagnostics are believable

Move on only when:

- one real hardware path is good enough to use repeatedly for further tuning

## Phase 5: Bring The DSP Baseline To Useful Quality

Objective:

- move from scaffold DSP to something that is practically useful

Tasks:

1. Keep the current 6-band fitting path aligned across:
   - self-test
   - manual audiogram
   - persistence
   - native engine
2. Improve:
   - gain mapping
   - WDRC behavior
   - limiter behavior
   - outer-band tuning at `250 Hz` and `6 kHz`
3. Add feedback-risk mitigation.
4. Add route-aware safety clamps where needed.

Outputs:

- better sounding baseline DSP
- safer live-assist behavior
- clearer tuning summaries

Validation:

- repeat listening checks on the first validated hardware path
- compare primary mode against fallback mode
- note whether `250 Hz` is muddy or `6 kHz` is harsh

Move on only when:

- the baseline DSP is no longer obviously prototype-only in normal use

## Phase 6: Make Fitting Metadata Hardware-Aware

Objective:

- make results traceable to the hardware used

Tasks:

1. Store which rig or route was used during:
   - self-test
   - manual entry
   - validation
2. Track:
   - mic path
   - output path
   - DAC/interface usage
   - primary vs fallback mode
3. Surface that information in:
   - profile summaries
   - reports
   - CSV/JSON export

Outputs:

- rig-aware results
- clearer validation provenance

Validation:

- exported data clearly states how the thresholds were obtained
- the operator can tell whether a result came from a reliable rig or fallback mode

Move on only when:

- saved results are no longer detached from the actual hardware path used

## Phase 7: Add Listening Programs

Objective:

- make the app useful in multiple real environments

Tasks:

1. Add named programs such as:
   - Conversation
   - Quiet
   - Street
   - TV
   - Music
2. Give each program real DSP differences:
   - gain offsets
   - compression tuning
   - speech focus bias
   - noise reduction strength
3. Support save/recall.

Outputs:

- usable listening programs
- persisted per-program settings

Validation:

- changing program changes actual engine behavior
- the change is audible on the validated real hardware path

Move on only when:

- programs are more than labels and help with real listening

## Phase 8: Add Safety And Reliability Hardening

Objective:

- make the system safer and easier to trust in repeated use

Tasks:

1. Add route-specific warnings.
2. Add output safety warnings.
3. Add repeated-xrun warnings.
4. Add route-mismatch warnings.
5. Add obvious fallback-mode switching when the preferred rig is not available.
6. Tighten self-test wording for real-user operation.

Outputs:

- safer operator workflow
- clearer recovery behavior

Validation:

- the app fails safe
- the user can tell why a route is blocked or downgraded

Move on only when:

- route and safety behavior are understandable without reading code

## Phase 9: Add Speech And Noise Optimization

Objective:

- improve usefulness without breaking latency

Tasks:

1. Add low-cost classical noise reduction first.
2. Evaluate speech-enhancement models only after measuring:
   - latency
   - battery impact
   - thermals
   - audible benefit
3. Keep heavy models off the critical path unless they clearly earn their cost.

Outputs:

- optional noise-reduction capability
- evidence-based model decisions

Validation:

- A/B compare on the validated primary rig
- reject features that worsen latency more than they help intelligibility

Move on only when:

- speech/noise processing helps more than it harms

## Phase 10: Expand The Device Matrix

Objective:

- broaden support only after the first hardware path is credible

Tasks:

1. Keep `Pixel_2` as emulator workflow baseline.
2. Expand phone testing in this order:
   - first stable phone baseline
   - `Samsung Galaxy S21 FE`
   - `Samsung Galaxy S7`
   - `Samsung Galaxy Note 8`
3. Add supported-device notes gradually.
4. Test Bluetooth only in the roles already allowed by policy.

Outputs:

- growing support matrix
- device-specific notes
- narrower unknowns

Validation:

- each added device gets:
   - route notes
   - latency notes
   - startup notes
   - DSP usability notes

Done when:

- there is a documented set of real devices and routes that are credibly usable

## Repeating Workflow For Every Implementation Slice

Use this loop for each feature:

1. Update the model first.
2. Update the engine or processing code next.
3. Update UI and operator-facing diagnostics.
4. Test in emulator if workflow-related.
5. Test on the current real phone baseline if audio-related.
6. Record what actually happened.
7. Update:
   - `docs/current-status.md`
   - `docs/testing-guide.md`
   - `README.md` if the product story changed
8. Only then move to the next slice.

## Decision Gates

Do not proceed to the next major phase until these are true:

- `Route gate`:
  At least one real route is stable enough for repeated testing.

- `DSP gate`:
  The current DSP change is audibly useful and not obviously unsafe.

- `Fallback gate`:
  The phone-only or simple wired fallback still works after changes.

- `Documentation gate`:
  The current truth is reflected in the repo docs.

## Immediate Recommended Workflow

From the current repo state, the practical next sequence is:

1. Replace stale hardware preset assumptions in the data model and UI.
2. Add separate input/output route diagnostics and persistence.
3. Validate one real phone baseline with wired headphones.
4. Attempt the preferred external mic path.
5. Attempt the preferred portable interface path.
6. Refine DSP based on those real results before broadening device support.
