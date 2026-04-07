# Changelog

All meaningful project updates should be recorded here at commit time.

## [Unreleased]

### Added

- step-by-step Android Studio testing guide in `docs/how-to-test-in-android-studio.md`
- step-by-step smartphone testing guide in `docs/how-to-test-on-smartphone.md`
- step-by-step implementation workflow in `docs/implementation-workflow.md`
- reference hardware test-rig preset for `Samsung Galaxy S21 FE`, `FiiO E10K`, `FiiO X5 2nd Gen`, and `SoundMagic E11C`
- profile action to apply the current Fiio/Galaxy validation preset
- maintained docs baseline:
  - `docs/quickstart.md`
  - `docs/usage-help.md`
  - `docs/testing-guide.md`
 - primary-vs-fallback hardware implementation plan centered on external wired mic, wired headphones, and validated DAC/interface paths
 - explicit AI/DSP planning notes for hearing-aid-like processing on phone hardware

### Changed

- seeded self-test and manual-audiogram drafts from the saved test-rig preset
- persisted test-rig preset selection in the hearing profile
- refreshed `README.md`, `docs/current-status.md`, `docs/quickstart.md`, `docs/testing-guide.md`, and `docs/usage-help.md` to reflect the current codebase state and current test-device order
- refreshed the architecture, product, and implementation docs to reflect the real default hardware direction and the need for hearing-aid-like DSP/AI running on the phone

## [0.5.0] - 2026-03-22

### Added

- implementation roadmap in `docs/implementation-plan.md` based on the LLM conversation logs in `llm-conv-logs/`
- current milestone tracker in `docs/current-status.md`
- repo-level changelog maintenance policy

### Changed

- clarified product position in `README.md`
- split Bluetooth strategy by use case:
  - wired-first for live environmental hearing assistance
  - Bluetooth supported for calls and media
  - `LE Audio` treated as a validated future path for broader use
- summarized completed vs remaining milestones in `README.md`

### Notes

- this entry establishes the documentation baseline for future commits
- local tag target for this state: `v0.5`
