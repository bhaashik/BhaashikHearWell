# Testing Guide

This document describes how to test the current prototype in a disciplined way.

## Test Modes

There are two meaningful test categories right now:

1. workflow testing
2. route / hardware testing

## Workflow Testing

Workflow testing can be done in:

- Android emulator
- physical device

Recommended checks:

1. launch the app
2. verify onboarding or seeded demo behavior
3. open profile
4. run self-test or manual audiogram
5. review and save results
6. inspect history
7. open clinician report
8. export plain text, CSV, and JSON
9. promote a historical result back to active

## Emulator Testing

Purpose:

- UI verification
- state-flow verification
- navigation/regression checks

Not suitable for:

- true audio validation
- true route validation
- real latency measurement

Expected emulator behavior:

- seeded `Emulator Demo` profile on first launch
- emulator banner visible on dashboard and profile
- fake engine backend
- simulated route and validation state

## Physical Device Testing

Purpose:

- route behavior
- latency diagnostics
- validation history
- realtime engine behavior

Minimum checks:

1. verify microphone permission flow
2. test `monitor`
3. test `amplify`
4. save a route validation
5. inspect route matrix output

## Current Reference Hardware Flow

Preferred current order:

1. `Samsung Galaxy S21 FE`
2. wired earphones for monitor baseline
3. `FiiO E10K` via OTG for amplify validation
4. `FiiO X5 2nd Gen` as listening reference where useful

## What To Record During Hardware Tests

For each route:

- exact output route
- whether monitor started
- whether amplify started
- reported latency
- xruns
- subjective audio stability
- whether the app recommendation matched reality

## Known Prototype Limits

- feedback suppression is not complete
- environment programs are not yet implemented
- emulator route data is synthetic
- Bluetooth live-assist behavior is intentionally conservative

