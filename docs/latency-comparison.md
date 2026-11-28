# Cross-device latency comparison

Does one of our test devices really have lower torch-call latency than another?
This compares the `latency_ms` history each device's run report persists (see
`RunReport.kt`) — the predictor's windowed, median-smoothed estimate of how
long `CameraManager.setTorchMode` takes to return, sampled roughly every 200ms
during a run. It's a smoothed trend, not raw per-call jitter — that's why the
curves below are smooth rather than spiky.

All runs: target 50.00 Hz, readout off (so UI recomposition isn't adding its
own latency into the measurement — see [AGENTS.md](../AGENTS.md)).

| Device | Android | mean latency | range |
|---|---|---|---|
| S21 (SM-G991B) | 15 (SDK 35) | **5.37 ms** | 4.04–5.90 ms |
| BV9900 Pro | 10 (SDK 29) | 6.26 ms | 5.97–7.58 ms |
| S24 (SM-S921B) | 17 (SDK 37) | *pending — device dropped off USB mid-session* | |

## Finding

**The S21 has lower, and more stable, torch-call latency than the Blackview
BV9900 Pro** — the opposite of what casual observation during earlier testing
suggested. The BV9900 Pro's latency sits almost a full millisecond higher
throughout the run, with a visible climb at both ends of the window.

![Per-device latency](charts/latency-per-device.png)

![Latency overlay](charts/latency-overlay.png)

This doesn't mean the BV9900 Pro strobes less accurately overall — the engine
compensates for predicted latency, so a consistently higher latency is easier
to correct for than an erratic one. Measured-Hz accuracy for the same two runs:

![Measured Hz overlay](charts/measured-hz-overlay.png)

Both track the 50 Hz target closely; the S21 shows tighter control once
settled (after the first ~2 readings), consistent with the standalone accuracy
comparison in the project conversation history (S21 had the lowest standard
deviation and smallest worst-case deviation of the three devices tested).

## Reproducing

```bash
# On each device: start a run with readout off, let it run ~10s, stop it,
# then pull the CSV it wrote.
adb -s <serial> pull /sdcard/Android/data/org.fenal.strobelight/files/<latest>.csv

# Then chart it:
python3 docs/scripts/plot_latency.py S21=path/to/s21.csv BV9900Pro=path/to/bv.csv
```

## TODO

- Add the S24 (SM-S921B, Android 17 / SDK 37) once it's back online — it
  disconnected from USB mid-session and wasn't recaptured yet.
