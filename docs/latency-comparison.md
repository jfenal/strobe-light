# Cross-device latency comparison

Does one of our test devices really have lower torch-call latency than another?
This compares the `latency_ms` history each device's run report persists (see
`RunReport.kt`) — the predictor's windowed, median-smoothed estimate of how
long `CameraManager.setTorchMode` takes to return, sampled roughly every 200ms
during a run. It's a smoothed trend, not raw per-call jitter — that's why the
curves below are smooth rather than spiky.

All runs: target 50.00 Hz, readout off (so UI recomposition isn't adding its
own latency into the measurement — see [AGENTS.md](../AGENTS.md)).

| Device | Android | mean latency | stdev | range |
|---|---|---|---|---|
| S24 (SM-S921B) | 17 (SDK 37) | **5.00 ms** | 0.73 | 3.07–5.85 ms |
| S21 (SM-G991B) | 15 (SDK 35) | 5.37 ms | **0.33** | 4.04–5.90 ms |
| BV9900 Pro | 10 (SDK 29) | 6.26 ms | 0.44 | 5.97–7.58 ms |

## Finding

**Both Samsung phones have meaningfully lower torch-call latency than the
Blackview BV9900 Pro** — the opposite of what casual observation during
earlier testing suggested. The BV9900 Pro sits roughly a full millisecond
above both Samsungs for the *entire* run (see the overlay chart below — its
line never crosses either Samsung's), with a visible climb at both ends of
the window.

Between the two Samsungs: the S24 has the lowest mean latency (5.00 ms) but
with a one-time dip to ~3 ms around index 7 that pulls its average down and
roughly doubles its standard deviation (0.73 vs the S21's 0.33). The S21 is
the most *consistent* of the three — tightest spread, no one-off excursions.
Neither Samsung's result changes the headline: both clearly beat the
BV9900 Pro throughout.

![Per-device latency](charts/latency-per-device.png)

![Latency overlay](charts/latency-overlay.png)

This doesn't mean the BV9900 Pro strobes less accurately overall — the engine
compensates for predicted latency, so a consistently higher latency is easier
to correct for than an erratic one. Measured-Hz accuracy for the same three runs:

![Measured Hz overlay](charts/measured-hz-overlay.png)

All three track the 50 Hz target closely once settled; the S21 shows the
tightest control, consistent with the standalone accuracy comparison earlier
in this project's testing (S21 had the lowest standard deviation and smallest
worst-case deviation of the three devices tested there too).

## Reproducing

```bash
# On each device: start a run with readout off, let it run ~10s, stop it,
# then pull the CSV it wrote.
adb -s <serial> pull /sdcard/Android/data/org.fenal.strobelight/files/<latest>.csv

# Then chart it:
python3 docs/scripts/plot_latency.py S21=path/to/s21.csv S24=path/to/s24.csv BV9900Pro=path/to/bv.csv
```
