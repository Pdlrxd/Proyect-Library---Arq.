import json, re, statistics
from pathlib import Path
import matplotlib.pyplot as plt
import numpy as np

CONCURRENCIES = [1, 10, 50, 100]
BASE = Path("docs/bench")
OUT = BASE / "charts"
OUT.mkdir(parents=True, exist_ok=True)

def load_jmeter_median(phase, label, metric):
    vals = []
    for c in CONCURRENCIES:
        runs = []
        for r in (1, 2, 3):
            data = json.loads((BASE / phase / f"report-c{c}-run{r}" / "statistics.json").read_text(encoding="utf-8"))
            runs.append(float(data[label][metric]))
        vals.append(statistics.median(runs))
    return vals

def load_ab_median(phase, pattern):
    vals = []
    for c in CONCURRENCIES:
        runs = []
        for r in (1, 2, 3):
            txt = (BASE / phase / f"ab-books-c{c}-run{r}.txt").read_text(encoding="utf-8")
            m = re.search(pattern, txt)
            runs.append(float(m.group(1)))
        vals.append(statistics.median(runs))
    return vals

jm_p95_base = load_jmeter_median("baseline", "GET /books", "pct2ResTime")
jm_p95_after = load_jmeter_median("after", "GET /books", "pct2ResTime")
ab_p95_base = load_ab_median("baseline", r"95%\s+(\d+)")
ab_p95_after = load_ab_median("after", r"95%\s+(\d+)")
ab_rps_base = load_ab_median("baseline", r"Requests per second:\s+([\d\.]+)")
ab_rps_after = load_ab_median("after", r"Requests per second:\s+([\d\.]+)")

plt.rcParams.update({"font.size": 10, "axes.grid": True, "grid.alpha": 0.3})
fig, (ax1, ax2) = plt.subplots(1, 2, figsize=(12, 4.8), dpi=160)
x = np.arange(len(CONCURRENCIES))
w = 0.35

b1 = ax1.bar(x - w/2, jm_p95_base, w, label="Baseline (10,000 books)", color="#d62728")
b2 = ax1.bar(x + w/2, jm_p95_after, w, label="After Pagination (size=20)", color="#1f77b4")
ax1.set_yscale("log")
ax1.set_xticks(x)
ax1.set_xticklabels([f"c={c}" for c in CONCURRENCIES])
ax1.set_ylabel("p95 Latency (ms, log scale)")
ax1.set_title("JMeter Mixed Workload - GET /books p95")
ax1.legend()
for bars in (b1, b2):
    for bar in bars:
        h = bar.get_height()
        ax1.annotate(f"{h:,.0f}", (bar.get_x() + bar.get_width()/2, h),
                     ha="center", va="bottom", fontsize=8, xytext=(0, 3), textcoords="offset points")

b3 = ax2.bar(x - w/2, ab_p95_base, w, label="Baseline (82.9 KB gzip)", color="#d62728")
b4 = ax2.bar(x + w/2, ab_p95_after, w, label="After Pagination (328 B gzip)", color="#2ca02c")
ax2.set_yscale("log")
ax2.set_xticks(x)
ax2.set_xticklabels([f"c={c}" for c in CONCURRENCIES])
ax2.set_ylabel("p95 Latency (ms, log scale)")
ax2.set_title("ApacheBench Isolated - GET /books p95")
ax2.legend()
for bars in (b3, b4):
    for bar in bars:
        h = bar.get_height()
        ax2.annotate(f"{h:,.0f}", (bar.get_x() + bar.get_width()/2, h),
                     ha="center", va="bottom", fontsize=8, xytext=(0, 3), textcoords="offset points")

fig.suptitle("Stage 4: GET /books p95 Latency Reduction (Median of 3 Runs)", fontsize=12, fontweight="bold")
fig.tight_layout()
fig.savefig(OUT / "books-p95-latency.png")
plt.close(fig)

fig, (ax1, ax2) = plt.subplots(1, 2, figsize=(12, 4.8), dpi=160)

ax1.plot(CONCURRENCIES, ab_rps_base, marker="o", linewidth=2, color="#d62728", label="Baseline (unbounded)")
ax1.plot(CONCURRENCIES, ab_rps_after, marker="s", linewidth=2, color="#2ca02c", label="After Pagination (size=20)")
ax1.set_xticks(CONCURRENCIES)
ax1.set_xlabel("Concurrency (c)")
ax1.set_ylabel("Throughput (req/s)")
ax1.set_title("ApacheBench GET /books Throughput")
ax1.legend()
for c, v in zip(CONCURRENCIES, ab_rps_after):
    ax1.annotate(f"{v:,.0f}", (c, v), textcoords="offset points", xytext=(0, 7), ha="center", fontsize=8, color="#1b5e20")
for c, v in zip(CONCURRENCIES, ab_rps_base):
    ax1.annotate(f"{v:.1f}", (c, v), textcoords="offset points", xytext=(0, 7), ha="center", fontsize=8, color="#8e0000")

endpoints = ["GET /books/{id}", "GET /books", "GET /members", "GET /loans/overdue"]
colors = ["#17becf", "#1f77b4", "#ff7f0e", "#9467bd"]
for ep, col in zip(endpoints, colors):
    y = load_jmeter_median("after", ep, "pct2ResTime")
    ax2.plot(CONCURRENCIES, y, marker="o", linewidth=2, label=ep, color=col)
ax2.set_yscale("log")
ax2.set_xticks(CONCURRENCIES)
ax2.set_xlabel("Concurrency (c)")
ax2.set_ylabel("p95 Latency (ms, log scale)")
ax2.set_title("JMeter After: p95 by Endpoint (Next Bottleneck)")
ax2.legend()

fig.suptitle("Stage 4: Throughput Gain vs. Remaining System Bottleneck", fontsize=12, fontweight="bold")
fig.tight_layout()
fig.savefig(OUT / "throughput-and-bottleneck.png")
plt.close(fig)

for p in sorted(OUT.glob("*.png")):
    print("OK:", p, f"({p.stat().st_size:,} bytes)")