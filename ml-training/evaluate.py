"""
Honest evaluation of the exported .tflite on the REAL held-out set, using the
TFLite interpreter + the SAME featurizer the app uses on-device.

    python evaluate.py

Watch the off-diagonal cells: PROMO_SPAM leaking into TRANSACTION_* is the
phishing failure mode we care about most.
"""

from __future__ import annotations

import argparse
import csv
import os

import numpy as np
import tensorflow as tf
from sklearn.metrics import classification_report, confusion_matrix

import featurizer as fz
import templates as t

HERE = os.path.dirname(os.path.abspath(__file__))
LABELS = t.LABEL_ORDER


def _load(path: str) -> list[tuple[str, str]]:
    with open(path, newline="", encoding="utf-8") as f:
        return [(r["text"].strip(), r["label"].strip().upper()) for r in csv.DictReader(f)]


def main() -> None:
    ap = argparse.ArgumentParser()
    ap.add_argument("--model", default=os.path.join(HERE, "exported", "sms_classifier.tflite"))
    ap.add_argument("--data", default=os.path.join(HERE, "data", "test_real.csv"))
    args = ap.parse_args()

    if not os.path.exists(args.model):
        raise SystemExit(f"Model not found: {args.model} (run train_keras.py first)")
    if not os.path.exists(args.data):
        raise SystemExit(f"Test data not found: {args.data} (add real_sms_labeled.csv + regenerate)")

    interp = tf.lite.Interpreter(model_path=args.model)
    interp.allocate_tensors()
    in_idx = interp.get_input_details()[0]["index"]
    out_idx = interp.get_output_details()[0]["index"]

    rows = _load(args.data)
    y_true, y_pred = [], []
    for sms, label in rows:
        vec = np.asarray([fz.featurize(sms)], dtype=np.float32)
        interp.set_tensor(in_idx, vec)
        interp.invoke()
        probs = interp.get_tensor(out_idx)[0]
        y_true.append(label)
        y_pred.append(LABELS[int(np.argmax(probs))])

    print(f"\nEvaluated {len(rows)} real messages\n")
    print("Confusion matrix (rows=true, cols=pred):")
    print("            " + "  ".join(f"{l[:8]:>8}" for l in LABELS))
    cm = confusion_matrix(y_true, y_pred, labels=LABELS)
    for i, lbl in enumerate(LABELS):
        print(f"{lbl:<12}" + "  ".join(f"{v:>8}" for v in cm[i]))
    print()
    print(classification_report(y_true, y_pred, labels=LABELS, digits=4, zero_division=0))


if __name__ == "__main__":
    main()
