"""
QUICK PROXY SCORE — not the shipped model.

mediapipe-model-maker needs Python 3.10/3.11 and won't install on every machine
(e.g. Python 3.9 / Apple Silicon). This script trains a lightweight TF-IDF +
LogisticRegression classifier on the SAME data/train.csv purely to sanity-check
the dataset: does it cleanly separate the 4 classes, and — critically — does
PROMO_SPAM (phishing) stay OUT of the TRANSACTION_* buckets?

A strong score here means the data is well-formed and separable; the real
on-device MobileBERT/.tflite (train.py) will do at least as well, usually better.

    python benchmark_sklearn.py
"""

from __future__ import annotations

import csv
import os

from sklearn.feature_extraction.text import TfidfVectorizer
from sklearn.linear_model import LogisticRegression
from sklearn.metrics import classification_report, confusion_matrix
from sklearn.model_selection import train_test_split
from sklearn.pipeline import Pipeline

HERE = os.path.dirname(os.path.abspath(__file__))
LABELS = ["TRANSACTION_DEBIT", "TRANSACTION_CREDIT", "OTP", "PROMO_SPAM"]


def load(path: str):
    texts, labels = [], []
    with open(path, newline="", encoding="utf-8") as f:
        for r in csv.DictReader(f):
            texts.append(r["text"])
            labels.append(r["label"])
    return texts, labels


def main() -> None:
    texts, labels = load(os.path.join(HERE, "data", "train.csv"))
    X_tr, X_te, y_tr, y_te = train_test_split(
        texts, labels, test_size=0.15, random_state=42, stratify=labels
    )

    model = Pipeline([
        ("tfidf", TfidfVectorizer(
            analyzer="char_wb", ngram_range=(3, 5), min_df=2, max_features=50000,
        )),
        ("clf", LogisticRegression(max_iter=2000, C=4.0)),
    ])
    model.fit(X_tr, y_tr)
    y_pred = model.predict(X_te)

    print(f"Trained on {len(X_tr)}, tested on {len(X_te)}\n")
    print("Confusion matrix (rows=true, cols=pred):")
    print("            " + "  ".join(f"{l[:8]:>8}" for l in LABELS))
    cm = confusion_matrix(y_te, y_pred, labels=LABELS)
    for i, lbl in enumerate(LABELS):
        print(f"{lbl:<12}" + "  ".join(f"{v:>8}" for v in cm[i]))
    print()
    print(classification_report(y_te, y_pred, labels=LABELS, digits=4, zero_division=0))

    # The metric that matters most: phishing leaking into transactions.
    promo_idx = LABELS.index("PROMO_SPAM")
    leaked = cm[promo_idx][LABELS.index("TRANSACTION_DEBIT")] + cm[promo_idx][LABELS.index("TRANSACTION_CREDIT")]
    total_promo = cm[promo_idx].sum()
    print(f"PROMO_SPAM → TRANSACTION leakage: {leaked}/{total_promo} "
          f"({100*leaked/max(total_promo,1):.2f}%)  ← the phishing bug we're killing")


if __name__ == "__main__":
    main()
