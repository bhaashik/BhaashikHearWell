# Product Specification

## Goal

BhaashikHearWell aims to provide practical hearing assistance on Android for users who cannot access or afford dedicated hearing aids. The app should work with ordinary wired earphones and, when available, low-cost DAC accessories.

## Primary users

- Adults with mild to moderate hearing loss who need a low-cost assistive option.
- Existing hearing-aid users who want a backup listening setup.
- Family members helping older users configure simple presets.
- Technically capable users who want deeper control of gain and environment profiles.

## Product principles

- Keep the first-run path simple enough for non-technical users.
- Prefer speech intelligibility over aggressively loud output.
- Make clinician-provided audiogram values optional rather than mandatory.
- Preserve offline core functionality for unreliable-network environments.
- Use transparent controls and plain language where possible.

## Phase 1 scope

- Android app scaffold with a stable navigation shell.
- A basic home screen for the hearing-assistance concept and mode tiers.
- App structure for future onboarding, hearing test, amplification, and settings flows.
- Documentation for signal-processing and product architecture.

Status: `Completed`

## Phase 2 scope

- Guided hearing self-test that creates a pseudo-audiogram.
- Manual audiogram entry and clinician report import.
- Realtime amplification chain with preset switching.
- Environment programs such as quiet, conversation, street, and TV.
- User safety constraints for output gain and listening duration.

Status: `Partially completed`

Currently implemented from this phase:

- guided self-test
- manual audiogram entry
- clinician-style report and export
- realtime amplification chain
- output comfort ceiling and limiter

Still remaining from this phase:

- named listening programs
- stronger long-session safety features

## Non-goals for the initial scaffold

- Medical diagnosis or replacement for a licensed audiologist.
- Full Bluetooth hearing-aid interoperability.
- Cloud-dependent inference for the basic listening path.
- Automatic fitting that runs without user review or confirmation.

## Current Prototype Capabilities

The current prototype already supports:

- onboarding and persisted hearing profile
- guided self-test and manual audiogram entry
- history, review, and retest flows
- printable reports and structured export
- route validation and route recommendations
- emulator-safe demo mode for workflow testing

## Configuration modes

### Basic mode

- Volume
- Speech clarity
- Noise reduction level
- Environment preset selection

### Advanced mode

- Multi-band gain controls
- Compression behavior
- Directionality preference
- Program save and recall

### Expert mode

- Fine-grained filter control
- Latency and power tradeoff settings
- Input routing preferences
- Debug views for spectral and fitting information
