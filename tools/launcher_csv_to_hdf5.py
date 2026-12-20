#!/usr/bin/env python3
"""Convert PollenLauncherTuner CSV logs into one HDF5 file for offline study.

Get the logs off the Control Hub first (robot Wi-Fi or USB):
    adb pull /sdcard/FIRST/data ./launcher_logs

Then convert (needs numpy and h5py, both included with Anaconda):
    python tools/launcher_csv_to_hdf5.py launcher_logs -o launcher_runs.h5

Each CSV becomes one group, named after the file (e.g. /launcher_20261220_113512):
    datasets   t_s, pos_ticks, raw_vel_tps, vel_tps, target_tps, error_tps, power,
               voltage, ready, feeding, intake_on, shot, in_shot, loop_ms
    shots      one row per detected shot: shot, t_start_s, vel_before_tps,
               vel_min_tps, dip_tps, recovery_s, recovered
    attrs      the tuner settings the run was recorded with (kF, kP, target_tps, ...)

Running it again adds new runs and skips ones already in the file (use --overwrite to
replace them). Use --summary to only print the per-shot table without writing HDF5.
"""

import argparse
import sys
from pathlib import Path

import numpy as np

INT_COLUMNS = {"pos_ticks", "ready", "feeding", "intake_on", "shot", "in_shot"}


def parse_value(text):
    """Turn a header value into bool / int / float when possible."""
    if text.lower() in ("true", "false"):
        return text.lower() == "true"
    for cast in (int, float):
        try:
            return cast(text)
        except ValueError:
            pass
    return text


def read_log(path):
    """Return (settings dict, {column: array}) for one tuner CSV."""
    settings, header = {}, None
    with open(path, "r", encoding="utf-8") as f:
        for line in f:
            line = line.strip()
            if line.startswith("#"):
                key, _, value = line[1:].strip().partition("=")
                settings[key.strip()] = parse_value(value.strip())
            elif line:
                header = line.split(",")
                break
    if header is None:
        raise ValueError(f"{path}: no column header found")

    data = np.genfromtxt(path, delimiter=",", comments="#", skip_header=0,
                         names=None, dtype=float, invalid_raise=False)
    # genfromtxt keeps the header row as NaNs; drop any row that isn't all numbers
    data = np.atleast_2d(data)
    data = data[~np.isnan(data).any(axis=1)] if data.size else np.empty((0, len(header)))
    if data.shape[1] != len(header):
        raise ValueError(f"{path}: {data.shape[1]} columns but header has {len(header)}")

    columns = {}
    for i, name in enumerate(header):
        col = data[:, i]
        columns[name] = col.astype(np.int64) if name in INT_COLUMNS else col
    return settings, columns


def shot_table(c):
    """One record per shot the tuner detected, from the shot / in_shot columns."""
    dtype = [("shot", "i4"), ("t_start_s", "f8"), ("vel_before_tps", "f8"),
             ("vel_min_tps", "f8"), ("dip_tps", "f8"), ("recovery_s", "f8"),
             ("recovered", "?")]
    t, vel, ready = c["t_s"], c["vel_tps"], c["ready"]
    shot, in_shot = c["shot"], c["in_shot"]
    rows = []
    for k in np.unique(shot[(shot > 0) & (in_shot == 1)]):
        idx = np.flatnonzero((shot == k) & (in_shot == 1))
        start, last = idx[0], idx[-1]
        before = np.flatnonzero(ready[:start] == 1)
        vel_before = vel[before[-1]] if before.size else vel[max(start - 1, 0)]
        end = last + 1 if last + 1 < len(t) else last
        recovered = bool(ready[end] == 1) if end != last else False
        vel_min = vel[start:end + 1].min()
        rows.append((k, t[start], vel_before, vel_min, vel_before - vel_min,
                     t[end] - t[start], recovered))
    return np.array(rows, dtype=dtype)


def print_summary(name, settings, shots):
    keys = ("target_tps", "kF", "kP", "bang_bang", "kick_power")
    print(f"\n{name}  " + "  ".join(f"{k}={settings.get(k)}" for k in keys if k in settings))
    if len(shots) == 0:
        print("  no shots detected")
        return
    print("  shot   t_start   before    min     dip   recovery")
    for s in shots:
        rec = f"{s['recovery_s'] * 1000:6.0f} ms" if s["recovered"] else "  not recovered"
        print(f"  {s['shot']:4d} {s['t_start_s']:8.2f}s {s['vel_before_tps']:7.0f} "
              f"{s['vel_min_tps']:7.0f} {s['dip_tps']:6.0f}  {rec}")


def collect(paths):
    files = []
    for p in map(Path, paths):
        files += sorted(p.rglob("*.csv")) if p.is_dir() else [p]
    return files


def main():
    ap = argparse.ArgumentParser(description=__doc__.split("\n")[0])
    ap.add_argument("inputs", nargs="+", help="CSV files or folders of CSV files")
    ap.add_argument("-o", "--output", default="launcher_runs.h5", help="HDF5 file to write")
    ap.add_argument("--overwrite", action="store_true", help="replace runs already in the file")
    ap.add_argument("--summary", action="store_true", help="print the shot table only")
    args = ap.parse_args()

    files = collect(args.inputs)
    if not files:
        sys.exit("No CSV files found.")

    runs = []
    for path in files:
        try:
            settings, columns = read_log(path)
        except (OSError, ValueError) as e:
            print(f"skipping {path}: {e}")
            continue
        shots = shot_table(columns)
        print_summary(path.stem, settings, shots)
        runs.append((path, settings, columns, shots))

    if args.summary:
        return

    import h5py  # only needed for writing

    written = 0
    with h5py.File(args.output, "a") as h5:
        for path, settings, columns, shots in runs:
            name = path.stem
            if name in h5:
                if not args.overwrite:
                    print(f"{name}: already in {args.output}, skipped (use --overwrite)")
                    continue
                del h5[name]
            g = h5.create_group(name)
            for key, value in settings.items():
                g.attrs[key] = value
            g.attrs["source_file"] = path.name
            g.attrs["rows"] = len(columns["t_s"])
            for col, values in columns.items():
                g.create_dataset(col, data=values, compression="gzip")
            g.create_dataset("shots", data=shots)
            written += 1
    print(f"\nWrote {written} run(s) to {args.output}")


if __name__ == "__main__":
    main()
