#!/usr/bin/env python3
"""Chart measured_hz / latency_ms from strobe-light run-report CSVs.

Usage: python3 plot_latency.py <device_label>=<csv_path> [...]
Reads each CSV's "index,measured_hz" and "index,latency_ms" sections
(see RunReport.kt) and writes two charts into docs/charts/.
"""
import re
import sys
from pathlib import Path

import matplotlib.pyplot as plt

# Context for each device, used only for chart titles. Collected via
# `adb shell getprop ro.product.model` / `ro.build.version.release` / `ro.build.version.sdk`.
DEVICE_INFO = {
    "S24": "Samsung SM-S921B, Android 17 (SDK 37)",
    "S21": "Samsung SM-G991B, Android 15 (SDK 35)",
    "BV9900Pro": "Blackview BV9900 Pro, Android 10 (SDK 29)",
}

OUT_DIR = Path(__file__).resolve().parent.parent / "charts"


def parse_section(text: str, header: str) -> list[float]:
    lines = text.splitlines()
    try:
        start = lines.index(header) + 1
    except ValueError:
        return []
    values = []
    for line in lines[start:]:
        m = re.match(r"^\d+,([\d.]+)$", line)
        if not m:
            break
        values.append(float(m.group(1)))
    return values


def load(path: Path) -> tuple[list[float], list[float]]:
    text = path.read_text()
    return parse_section(text, "index,measured_hz"), parse_section(text, "index,latency_ms")


def main() -> None:
    OUT_DIR.mkdir(parents=True, exist_ok=True)
    datasets = {}
    for arg in sys.argv[1:]:
        label, path = arg.split("=", 1)
        datasets[label] = load(Path(path))

    fig, axes = plt.subplots(len(datasets), 1, figsize=(8, 3 * len(datasets)), sharex=False)
    if len(datasets) == 1:
        axes = [axes]
    for ax, (label, (_, latency)) in zip(axes, datasets.items()):
        ax.plot(latency, color="#6750A4", linewidth=1.2)
        ax.set_title(f"{label} — {DEVICE_INFO.get(label, 'unknown device')}")
        ax.set_ylabel("latency (ms)")
        ax.set_ylim(bottom=0)
    axes[-1].set_xlabel("reading index (most recent readings of the run)")
    fig.tight_layout()
    fig.savefig(OUT_DIR / "latency-per-device.png", dpi=150)
    print(f"wrote {OUT_DIR / 'latency-per-device.png'}")

    fig2, ax2 = plt.subplots(figsize=(8, 4.5))
    for label, (_, latency) in datasets.items():
        ax2.plot(latency, label=label, linewidth=1.2)
    ax2.set_title("Call latency (torch on/off call duration) — overlay")
    ax2.set_xlabel("reading index (most recent readings of the run)")
    ax2.set_ylabel("latency (ms)")
    ax2.set_ylim(bottom=0)
    ax2.legend()
    fig2.tight_layout()
    fig2.savefig(OUT_DIR / "latency-overlay.png", dpi=150)
    print(f"wrote {OUT_DIR / 'latency-overlay.png'}")

    fig3, ax3 = plt.subplots(figsize=(8, 4.5))
    for label, (hz, _) in datasets.items():
        ax3.plot(hz, label=label, linewidth=1.2)
    ax3.axhline(50.0, color="black", linewidth=0.8, linestyle="--", label="target (50 Hz)")
    ax3.set_title("Measured frequency — overlay")
    ax3.set_xlabel("reading index (most recent readings of the run)")
    ax3.set_ylabel("measured Hz")
    ax3.legend()
    fig3.tight_layout()
    fig3.savefig(OUT_DIR / "measured-hz-overlay.png", dpi=150)
    print(f"wrote {OUT_DIR / 'measured-hz-overlay.png'}")


if __name__ == "__main__":
    main()
