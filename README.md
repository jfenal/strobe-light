# Strobe Light

A minimal Android app that blinks the camera torch at a precise, tunable
frequency — built to check turntable speed against a strobe disc under mains
light (50 Hz / 60 Hz, or 25/33⅓/45/78-derived rates), and anything else from
1.00 to 100.99 Hz.

The interesting part isn't the UI, it's the scheduling: `CameraManager.setTorchMode`
has real, variable latency, so a naive fixed-interval sleep loop drifts off target.
The engine predicts that latency from a rolling window of recent calls and
compensates for it every cycle, instead of just hoping for the best.

<p align="center">
  <img src="docs/screenshots/day.png" width="280" alt="Day theme, mid-run readout with sparkline charts">
  &nbsp;&nbsp;
  <img src="docs/screenshots/night.png" width="280" alt="Night theme, mid-run readout with sparkline charts">
</p>

## Features

- Tunable frequency: two sliders (whole Hz 1–100, hundredths 0–99) plus a
  numeric text entry field, all kept in sync.
- Drift-free scheduling via an absolute-deadline phase anchor, with
  confidence-weighted predictive latency compensation (see `LatencyPredictor`
  and `StrobeEngine.correctionNanos`).
- Live measured frequency, jitter range, and a green/orange/red accuracy
  indicator — shown only when the readout toggle is on, since pushing numbers
  to the UI every cycle competes with the strobe thread for CPU and measurably
  hurts timing accuracy. Stop always reveals the full run's results
  (sparkline charts for measured Hz and call latency, plus a summary)
  regardless of what the toggle was set to during the run.
- Day/night theme toggle, so switching it on in a dark room doesn't blind you
  with a white background.
- Each run is persisted as a CSV report (`measured_hz` and `latency_ms`
  history) under the app's external files directory, for comparing accuracy
  and latency across devices after the fact.

## Requirements

- Android 8.0 (API 26) or newer, with a camera flash.
- `applicationId`: `org.fenal.strobelight`.

## Build & run

```bash
JAVA_HOME=/tmp/jdk17 ./gradlew assembleDebug
adb install -r app/build/outputs/apk/debug/app-debug.apk
```

See [AGENTS.md](AGENTS.md) for the full build/test workflow, including how to
run a single test class.

## Testing

The engine math (`PhaseAnchor`, `LatencyPredictor`, `MeasuredFrequencyTracker`,
`StrobeEngine.correctionNanos`) is pure Kotlin with no Android dependency, and
is covered by JVM unit tests (`./gradlew test`). Actual torch timing is
hardware-dependent and varies noticeably between devices, so real validation
needs a physical device — the sparkline charts and persisted CSV reports exist
specifically to make that comparison possible.

## License

[MIT](LICENSE)
