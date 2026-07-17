"""
Build the labeled training CSV.

    python generate_dataset.py --per-class 10000

Pipeline:  templates × realistic values (generators) × augmentation
           + drop-in custom_data/*.csv  →  data/train.csv
           + real_sms_labeled.csv (kept SEPARATE) → data/test_real.csv

CSV schema everywhere: two columns  ->  text,label
Valid labels: TRANSACTION_DEBIT, TRANSACTION_CREDIT, OTP, PROMO_SPAM
"""

from __future__ import annotations

import argparse
import csv
import glob
import os
import random

import augment as aug
import templates as t

HERE = os.path.dirname(os.path.abspath(__file__))
DATA_DIR = os.path.join(HERE, "data")
CUSTOM_DIR = os.path.join(HERE, "custom_data")
REAL_TEST = os.path.join(HERE, "real_sms_labeled.csv")


def _generate_synthetic(per_class: int, do_augment: bool) -> list[tuple[str, str]]:
    rows: list[tuple[str, str]] = []
    for label in t.LABEL_ORDER:
        shapes = t.CLASSES[label]
        seen: set[str] = set()
        attempts = 0
        # over-sample then dedupe to hit the target count of *distinct* strings
        while len(seen) < per_class and attempts < per_class * 20:
            attempts += 1
            text = t.fill(random.choice(shapes))
            if do_augment:
                text = aug.augment(text)
            if text and text not in seen:
                seen.add(text)
        if len(seen) < per_class:
            print(f"  ! {label}: only {len(seen)} distinct rows "
                  f"(add more templates to reach {per_class})")
        rows.extend((text, label) for text in seen)
    return rows


def _read_csv_rows(path: str) -> list[tuple[str, str]]:
    out: list[tuple[str, str]] = []
    with open(path, newline="", encoding="utf-8") as f:
        reader = csv.DictReader(f)
        cols = {c.lower(): c for c in (reader.fieldnames or [])}
        if "text" not in cols or "label" not in cols:
            raise ValueError(f"{path}: expected 'text' and 'label' columns, got {reader.fieldnames}")
        for r in reader:
            text = (r[cols["text"]] or "").strip()
            label = (r[cols["label"]] or "").strip().upper()
            if not text:
                continue
            if label not in t.LABEL_ORDER:
                raise ValueError(f"{path}: unknown label '{label}' (valid: {t.LABEL_ORDER})")
            out.append((text, label))
    return out


def _load_custom() -> list[tuple[str, str]]:
    rows: list[tuple[str, str]] = []
    for path in sorted(glob.glob(os.path.join(CUSTOM_DIR, "*.csv"))):
        added = _read_csv_rows(path)
        rows.extend(added)
        print(f"  + custom_data/{os.path.basename(path)}: {len(added)} rows")
    return rows


def _write_csv(path: str, rows: list[tuple[str, str]]) -> None:
    os.makedirs(os.path.dirname(path), exist_ok=True)
    with open(path, "w", newline="", encoding="utf-8") as f:
        w = csv.writer(f)
        w.writerow(["text", "label"])
        w.writerows(rows)


def _distribution(rows: list[tuple[str, str]]) -> dict[str, int]:
    dist = {lbl: 0 for lbl in t.LABEL_ORDER}
    for _, lbl in rows:
        dist[lbl] += 1
    return dist


def main() -> None:
    ap = argparse.ArgumentParser()
    ap.add_argument("--per-class", type=int, default=10000,
                    help="target distinct synthetic rows per class")
    ap.add_argument("--seed", type=int, default=42)
    ap.add_argument("--no-augment", action="store_true")
    args = ap.parse_args()

    random.seed(args.seed)

    print("Generating synthetic rows...")
    rows = _generate_synthetic(args.per_class, do_augment=not args.no_augment)

    print("Loading custom_data/...")
    rows.extend(_load_custom())

    random.shuffle(rows)
    _write_csv(os.path.join(DATA_DIR, "train.csv"), rows)

    print(f"\nWrote data/train.csv  ({len(rows)} rows)")
    for lbl, n in _distribution(rows).items():
        print(f"   {lbl:<20} {n}")

    if os.path.exists(REAL_TEST):
        real = _read_csv_rows(REAL_TEST)
        _write_csv(os.path.join(DATA_DIR, "test_real.csv"), real)
        print(f"\nWrote data/test_real.csv  ({len(real)} real rows) — the honest test set")
        for lbl, n in _distribution(real).items():
            print(f"   {lbl:<20} {n}")
    else:
        print("\nNo real_sms_labeled.csv found — train.py will hold out a synthetic test split.")
        print("Add hand-labeled real SMS there for a trustworthy accuracy number.")


if __name__ == "__main__":
    main()
