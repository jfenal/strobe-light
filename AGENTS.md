# AGENTS.md

Instructions for AI coding agents working in this repo.

## What this is

Android app (Kotlin, Jetpack Compose, Camera2) that blinks the camera torch at a
tunable frequency (1–100.99 Hz, 0.01 Hz steps). Core challenge is scheduling
precision: `CameraManager.setTorchMode` has non-trivial, variable latency, so the
engine predicts and compensates for it rather than just sleeping a fixed interval.

## Build & test

```bash
JAVA_HOME=/tmp/jdk17 ./gradlew test assembleDebug --console=plain
```

A JDK 17 is required and may not be the system default — always set `JAVA_HOME`
explicitly as above. Run a single test class with:

```bash
JAVA_HOME=/tmp/jdk17 ./gradlew testDebugUnitTest --tests "org.fenal.strobelight.RunStatsTest"
```

(`--tests` only works on the `testDebugUnitTest` task name, not the `test`
aggregate task.)

## Conventions

- **TDD, strictly.** Every class under `app/src/main/kotlin` has a matching test
  under `app/src/test/kotlin`. Write the failing test first, watch it fail, then
  implement.
- **Locale-safe number formatting everywhere a value is persisted or parsed**
  (CSV reports, frequency text input). Use `String.format(Locale.ROOT, ...)`, never
  the device locale — a comma-decimal locale (French, etc.) will otherwise corrupt
  CSV files whose column separator is also a comma. See `RunReport.kt` and its
  locale-switching regression test for the pattern.
- **Nothing updates the UI live during a run unless the readout toggle is on.**
  `MainActivity`'s `onReading` always accumulates into `RunStats` (cheap, in-memory
  only) but only writes to Compose state when `liveReadoutEnabled` is true — that's
  the actual cost/benefit the toggle exists to trade off. Stop always reveals the
  accumulated results regardless of the toggle. Don't reintroduce unconditional
  live Compose updates in the strobe loop; it was measured to cost real accuracy
  (recomposition competes with the torch-toggling thread for CPU/scheduling).
- **The core engine (`StrobeEngine`, `PhaseAnchor`, `LatencyPredictor`,
  `MeasuredFrequencyTracker`) is pure/testable Kotlin with no Android framework
  dependency** except the `CameraManager` call itself. Keep it that way — test
  the math without an emulator or device.

## Testing on real devices

Unit tests run on the JVM and don't exercise actual torch timing. Real validation
requires a physical device (torch latency is hardware/driver-dependent and varies
significantly between devices). `adb shell input tap/swipe` driven UI automation
works on most devices but has proven unreliable on at least one (a budget/rugged
phone whose digitizer seems to drop synthetic touch events) — if an automated
Start/Stop loop seems to hang, verify with a screenshot before assuming the app
is broken, and fall back to asking a human to tap physically rather than leaving
the torch running unattended.

Run reports are written as CSV to `getExternalFilesDir(null)` on the device
(`strobe_run_<timestamp>.csv`), pullable via `adb pull`, useful for comparing
accuracy/latency across devices after a test run.
