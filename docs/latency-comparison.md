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

## With outliers trimmed

Dropping the single highest and lowest reading from each device's 50-sample
window (~5% of the data) doesn't change the latency ranking, but it flips the
accuracy picture:

| Device | trimmed latency mean | trimmed latency stdev | trimmed \|avg Hz − 50\| | trimmed Hz stdev |
|---|---|---|---|---|
| S24 | **5.02 ms** | 0.68 | 0.33 | 1.51 |
| S21 | 5.38 ms | **0.26** | 0.30 | 0.60 |
| BV9900 Pro | 6.24 ms | 0.41 | **0.09** | **0.30** |

- **Latency ranking is unchanged**: S24 lowest, BV9900 Pro still clearly
  worst — the gap isn't an artifact of outliers.
- **Accuracy flips**: once the one-off excursions are removed, the
  **BV9900 Pro is actually the most accurate and most consistent on
  frequency** (0.09 Hz off target, tightest spread) — its raw, untrimmed
  numbers looked mediocre specifically because of outliers, not its typical
  behavior. S24 remains the noisiest on accuracy even after trimming.

![Latency overlay, trimmed](charts/latency-overlay-trimmed.png)

![Measured Hz overlay, trimmed](charts/measured-hz-overlay-trimmed.png)

(Gaps in each line mark the trimmed point(s) for that device — only ~1 point
per end per device with n=50, so the latency chart barely changes shape, but
the frequency chart makes the accuracy flip obvious: BV9900 Pro (green) hugs
the target line almost perfectly once its one outlier is gone, while S24
(orange) keeps swinging widely even with its two worst points removed.)

No device wins on every axis: S24 for raw latency, S21 for latency
*consistency*, BV9900 Pro for accuracy once outliers are set aside.

That last point matters more than it might look for this app's actual use
case: checking turntable speed against a strobe disc under the light. That
doesn't need a glitch-free *run* — it needs a few consecutive glitch-free
*seconds* for the eye to read the disc as stationary or drifting, and the
BV9900 Pro's hiccups are brief (~1s, every ~10s per the earlier per-device
chart) with long clean stretches in between. For that use, the BV9900 Pro's
better steady-state accuracy (0.09 Hz off vs 0.30/0.33) is arguably the more
decisive number here, not its worse worst-case or higher raw latency — both
of which a turntable user would simply wait out. S21 stays the pick if what
you need is predictable behavior over an entire run with no exceptions
tolerated at all.

## Reproducing

```bash
# On each device: start a run with readout off, let it run ~10s, stop it,
# then pull the CSV it wrote.
adb -s <serial> pull /sdcard/Android/data/org.fenal.strobelight/files/<latest>.csv

# Then chart it:
python3 docs/scripts/plot_latency.py S21=path/to/s21.csv S24=path/to/s24.csv BV9900Pro=path/to/bv.csv
```
