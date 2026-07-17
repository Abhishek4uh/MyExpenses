"""
Train the on-device SMS classifier with plain TensorFlow/Keras and export a
TFLite model. Uses ONLY preinstalled Colab packages (tensorflow, numpy) — no
fragile mediapipe-model-maker install.

    python train_keras.py

Pipeline: data/train.csv -> SmsTextFeaturizer hashed vectors -> small MLP ->
exported/sms_classifier.tflite  (input float[1][4096], output softmax[4]).

Label order = templates.LABEL_ORDER, which matches the SmsMessageType enum
ordinals in the app, so output index i maps directly to SmsMessageType.entries[i].
"""

from __future__ import annotations

import csv
import os

import numpy as np
import tensorflow as tf

import featurizer as fz
import templates as t

HERE = os.path.dirname(os.path.abspath(__file__))
TRAIN_CSV = os.path.join(HERE, "data", "train.csv")
TEST_CSV = os.path.join(HERE, "data", "test_real.csv")
EXPORT_DIR = os.path.join(HERE, "exported")
MODEL_PATH = os.path.join(EXPORT_DIR, "sms_classifier.tflite")

LABELS = t.LABEL_ORDER
LABEL_INDEX = {label: i for i, label in enumerate(LABELS)}


def _load(path: str) -> tuple[np.ndarray, np.ndarray]:
    xs, ys = [], []
    with open(path, newline="", encoding="utf-8") as f:
        for r in csv.DictReader(f):
            xs.append(fz.featurize(r["text"]))
            ys.append(LABEL_INDEX[r["label"].strip().upper()])
    return np.asarray(xs, dtype=np.float32), np.asarray(ys, dtype=np.int32)


def main() -> None:
    print("Featurizing training data (hashing trick)...")
    X, y = _load(TRAIN_CSV)
    print(f"  {X.shape[0]} rows -> {X.shape[1]}-dim vectors")

    # shuffle
    rng = np.random.default_rng(42)
    perm = rng.permutation(len(X))
    X, y = X[perm], y[perm]

    if os.path.exists(TEST_CSV):
        X_test, y_test = _load(TEST_CSV)
        n_val = max(1, int(0.1 * len(X)))
        X_val, y_val = X[:n_val], y[:n_val]
        X_tr, y_tr = X[n_val:], y[n_val:]
        print(f"Using real held-out test set ({len(X_test)} rows)")
    else:
        n_test = int(0.1 * len(X))
        n_val = int(0.1 * len(X))
        X_test, y_test = X[:n_test], y[:n_test]
        X_val, y_val = X[n_test : n_test + n_val], y[n_test : n_test + n_val]
        X_tr, y_tr = X[n_test + n_val :], y[n_test + n_val :]
        print("No real test set — using a synthetic split (accuracy will be optimistic).")

    model = tf.keras.Sequential([
        tf.keras.layers.Input(shape=(fz.NUM_BUCKETS,)),
        tf.keras.layers.Dense(256, activation="relu"),
        tf.keras.layers.Dropout(0.3),
        tf.keras.layers.Dense(64, activation="relu"),
        tf.keras.layers.Dense(len(LABELS), activation="softmax"),
    ])
    model.compile(
        optimizer="adam",
        loss="sparse_categorical_crossentropy",
        metrics=["accuracy"],
    )
    model.fit(
        X_tr, y_tr,
        validation_data=(X_val, y_val),
        epochs=15, batch_size=64, verbose=2,
    )

    loss, acc = model.evaluate(X_test, y_test, verbose=0)
    print(f"\nTest accuracy = {acc:.4f}  (loss {loss:.4f})")

    os.makedirs(EXPORT_DIR, exist_ok=True)
    tflite = tf.lite.TFLiteConverter.from_keras_model(model).convert()
    with open(MODEL_PATH, "wb") as f:
        f.write(tflite)
    size_kb = os.path.getsize(MODEL_PATH) / 1024
    print(f"Exported {MODEL_PATH}  ({size_kb:.0f} KB)")
    print("Labels (output index order):", LABELS)
    print("\nNext: cp exported/sms_classifier.tflite ../app/src/main/assets/")


if __name__ == "__main__":
    main()
