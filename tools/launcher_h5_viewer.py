#!/usr/bin/env python3
"""Interactive viewer for pollen launcher logs (HDF5 from launcher_csv_to_hdf5.py, or raw CSVs).

    python tools/launcher_h5_viewer.py launcher_runs.h5
    python tools/launcher_h5_viewer.py launcher_logs            # folder of CSVs works too
    python tools/launcher_h5_viewer.py launcher_runs.h5 --png view.png   # save a picture, no window

Window:
  - Runs (left): tick one or more runs. Several runs are overlaid in different colours.
  - Channels (left): pick what to plot. Speeds go on the top plot; power-like values
    (anything between -1.5 and 1.5, such as power, ready, intake_on) go on the bottom plot.
  - "Align at shot 1": shifts each run so its first shot is at t = 0, to compare bursts.
  - "Shot markers": dotted lines where each detected shot started.
  - The table at the bottom lists each shot's dip and recovery time for the ticked runs,
    with the run's kF / kP / kick settings.
  - Use the toolbar's magnifier to zoom into a burst and the home button to zoom back out.

Works with any HDF5 file whose groups hold 1-D datasets; the x axis is t_s when present,
otherwise the sample number. Needs numpy, matplotlib and (for .h5 files) h5py: all in Anaconda.
"""

import argparse
import sys
from pathlib import Path

import numpy as np

COLORS = ["#1f77b4", "#d62728", "#2ca02c", "#9467bd", "#ff7f0e", "#17becf",
          "#8c564b", "#e377c2", "#7f7f7f", "#bcbd22"]
DEFAULT_CHANNELS = ("vel_tps", "target_tps", "power")
SETTING_KEYS = ("target_tps", "kF", "kP", "bang_bang", "kick_power")
MAX_RUN_BOXES = 14


class Run:
    def __init__(self, name, attrs, data, shots=None):
        self.name, self.attrs, self.data = name, attrs, data
        self.shots = shots if shots is not None else np.zeros(0)

    @property
    def t(self):
        if "t_s" in self.data:
            return self.data["t_s"]
        return np.arange(len(next(iter(self.data.values()))), dtype=float)

    def first_shot_time(self):
        if len(self.shots) and "t_start_s" in self.shots.dtype.names:
            return float(self.shots["t_start_s"][0])
        return 0.0

    def label(self):
        bits = [f"{k}={_fmt(self.attrs[k])}" for k in SETTING_KEYS if k in self.attrs]
        return self.name + ("  (" + ", ".join(bits) + ")" if bits else "")


def _fmt(v):
    if isinstance(v, bytes):
        v = v.decode()
    if isinstance(v, (float, np.floating)):
        return f"{v:.4g}"
    return str(v)


# ---------------------------------------------------------------- loading

def load_h5(path):
    import h5py
    runs = []
    with h5py.File(path, "r") as f:
        def visit(name, obj):
            if not isinstance(obj, h5py.Group):
                return
            data = {k: obj[k][()] for k in obj
                    if isinstance(obj[k], h5py.Dataset) and obj[k].ndim == 1
                    and obj[k].dtype.names is None and np.issubdtype(obj[k].dtype, np.number)}
            if not data:
                return
            shots = obj["shots"][()] if "shots" in obj and obj["shots"].dtype.names else None
            attrs = {k: (v.item() if hasattr(v, "item") else v) for k, v in obj.attrs.items()}
            runs.append(Run(name, attrs, data, shots))

        root_data = [k for k in f if isinstance(f[k], h5py.Dataset)]
        if root_data:  # datasets at the top level count as a run too
            visit("/", f)
        f.visititems(visit)
    return runs


def load_csvs(path):
    sys.path.insert(0, str(Path(__file__).resolve().parent))
    from launcher_csv_to_hdf5 import collect, read_log, shot_table
    runs = []
    for p in collect([path]):
        settings, columns = read_log(p)
        runs.append(Run(p.stem, settings, columns, shot_table(columns)))
    return runs


def load(path):
    p = Path(path)
    if p.is_dir() or p.suffix.lower() == ".csv":
        return load_csvs(p)
    return load_h5(p)


# ---------------------------------------------------------------- viewer

class Viewer:
    def __init__(self, runs):
        import matplotlib.pyplot as plt
        from matplotlib.widgets import CheckButtons

        self.plt = plt
        self.runs = runs
        self.channels = sorted({c for r in runs for c in r.data if c != "t_s"})
        self.bottom = {c for c in self.channels if self._is_small(c)}

        self.fig = plt.figure(figsize=(15, 9))
        self.fig.canvas.manager.set_window_title("Pollen launcher log viewer") \
            if self.fig.canvas.manager else None
        self.ax_top = self.fig.add_axes([0.30, 0.42, 0.67, 0.53])
        self.ax_bot = self.fig.add_axes([0.30, 0.25, 0.67, 0.14], sharex=self.ax_top)
        self.ax_table = self.fig.add_axes([0.30, 0.01, 0.67, 0.16])
        self.ax_table.axis("off")

        shown = runs[-MAX_RUN_BOXES:]  # newest runs if there are lots
        self.shown_runs = shown
        run_labels = [r.name for r in shown]
        h_runs = min(0.04 * len(run_labels) + 0.03, 0.45)
        ax_runs = self.fig.add_axes([0.01, 0.95 - h_runs, 0.26, h_runs])
        ax_runs.set_title("Runs", loc="left", fontsize=10)
        self.cb_runs = CheckButtons(ax_runs, run_labels, [i == len(shown) - 1 for i in range(len(shown))])

        h_ch = min(0.028 * len(self.channels) + 0.03, 0.38)
        ax_ch = self.fig.add_axes([0.01, 0.92 - h_runs - h_ch, 0.26, h_ch])
        ax_ch.set_title("Channels", loc="left", fontsize=10)
        self.cb_ch = CheckButtons(ax_ch, self.channels, [c in DEFAULT_CHANNELS for c in self.channels])

        ax_opt = self.fig.add_axes([0.01, 0.02, 0.26, 0.08])
        self.cb_opt = CheckButtons(ax_opt, ["Align at shot 1", "Shot markers"], [False, True])

        for cb in (self.cb_runs, self.cb_ch, self.cb_opt):
            for lbl in cb.labels:
                lbl.set_fontsize(8)
            cb.on_clicked(lambda _label: self.redraw())

        if len(runs) > len(shown):
            self.fig.text(0.01, 0.97, f"showing newest {len(shown)} of {len(runs)} runs "
                          "(use --match to pick)", fontsize=8, color="gray")
        self.redraw()

    def _is_small(self, ch):
        vals = [r.data[ch] for r in self.runs if ch in r.data and len(r.data[ch])]
        if not vals:
            return False
        lo = min(float(np.nanmin(v)) for v in vals)
        hi = max(float(np.nanmax(v)) for v in vals)
        return -1.5 <= lo and hi <= 1.5

    def redraw(self):
        run_on = self.cb_runs.get_status()
        ch_on = dict(zip(self.channels, self.cb_ch.get_status()))
        align, markers = self.cb_opt.get_status()
        runs = [r for r, on in zip(self.shown_runs, run_on) if on]

        self.ax_top.clear()
        self.ax_bot.clear()
        styles = ["-", "--", ":", "-."]
        for i, run in enumerate(runs):
            color = COLORS[i % len(COLORS)]
            t = run.t - (run.first_shot_time() if align else 0.0)
            for j, ch in enumerate(c for c in self.channels if ch_on[c]):
                if ch not in run.data:
                    continue
                ax = self.ax_bot if ch in self.bottom else self.ax_top
                ls = styles[j % len(styles)]
                alpha = 0.45 if ch == "raw_vel_tps" else 1.0
                ax.plot(t, run.data[ch], ls, color=color, lw=1.2, alpha=alpha,
                        label=f"{run.name}: {ch}" if len(runs) > 1 else ch)
            if markers and len(run.shots):
                for s in run.shots["t_start_s"]:
                    x = s - (run.first_shot_time() if align else 0.0)
                    self.ax_top.axvline(x, color=color, ls=":", lw=0.8, alpha=0.7)
                    self.ax_bot.axvline(x, color=color, ls=":", lw=0.8, alpha=0.7)

        xlabel = "time from shot 1 (s)" if align else "time (s)"
        self.ax_top.set_ylabel("ticks / s")
        self.ax_bot.set_ylabel("0..1")
        self.ax_bot.set_xlabel(xlabel)
        self.ax_top.grid(alpha=0.3)
        self.ax_bot.grid(alpha=0.3)
        self.ax_top.tick_params(labelbottom=False)
        for ax in (self.ax_top, self.ax_bot):
            if ax.lines:
                ax.legend(fontsize=7, loc="lower right", ncol=2)
        title = runs[0].label() if len(runs) == 1 else f"{len(runs)} runs overlaid"
        self.ax_top.set_title(title if runs else "Tick a run on the left", fontsize=10)

        self._draw_table(runs)
        self.fig.canvas.draw_idle()

    def _draw_table(self, runs):
        self.ax_table.clear()
        self.ax_table.axis("off")
        lines = []
        for i, run in enumerate(runs[:4]):
            settings = "  ".join(f"{k}={_fmt(run.attrs[k])}" for k in SETTING_KEYS if k in run.attrs)
            lines.append(f"{run.name}   {settings}")
            if not len(run.shots):
                lines.append("    no shots detected")
                continue
            dips = run.shots["dip_tps"]
            recs = run.shots["recovery_s"][run.shots["recovered"]] * 1000
            parts = []
            for s in run.shots[:8]:
                rec = f"{s['recovery_s'] * 1000:.0f}ms" if s["recovered"] else "no rec."
                parts.append(f"#{s['shot']}: -{s['dip_tps']:.0f} / {rec}")
            lines.append("    " + "   ".join(parts))
            spread = f"dip {dips.min():.0f}-{dips.max():.0f} tps"
            if len(recs):
                spread += f", recovery {recs.min():.0f}-{recs.max():.0f} ms"
            lines.append(f"    {len(run.shots)} shots, {spread}")
        if len(runs) > 4:
            lines.append(f"(+{len(runs) - 4} more runs ticked)")
        self.ax_table.text(0, 1, "\n".join(lines) or "", va="top", family="monospace", fontsize=8)


def main():
    ap = argparse.ArgumentParser(description="Pollen launcher log viewer")
    ap.add_argument("file", help="HDF5 file, a CSV, or a folder of CSVs")
    ap.add_argument("--match", help="only runs whose name contains this text")
    ap.add_argument("--png", help="save the view to this image instead of opening a window")
    ap.add_argument("--all", action="store_true", help="with --png: tick every run")
    args = ap.parse_args()

    if args.png:
        import matplotlib
        matplotlib.use("Agg")

    runs = load(args.file)
    if args.match:
        runs = [r for r in runs if args.match in r.name]
    if not runs:
        sys.exit("No runs with 1-D data found.")
    runs.sort(key=lambda r: r.name)

    v = Viewer(runs)
    if args.png:
        if args.all:
            for i, on in enumerate(v.cb_runs.get_status()):
                if not on:
                    v.cb_runs.set_active(i)
        v.fig.savefig(args.png, dpi=110)
        print(f"saved {args.png}")
    else:
        v.plt.show()


if __name__ == "__main__":
    main()
