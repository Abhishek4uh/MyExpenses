# SMS Classifier — Training Pipeline

Trains the on-device text classifier that decides what each incoming SMS **is**,
so the app stops misreading phishing/loan offers as transactions. Produces a
single `sms_classifier.tflite` that gets bundled into the app.

> **This is offline and separate from the app.** Nothing here runs during a
> Gradle build or on the phone. You run it on your computer when you want to
> improve the model, then copy the resulting `.tflite` into the app and rebuild.
> The phone only *runs* the finished model (read-only inference, <50 ms/SMS).

```
        YOUR COMPUTER (Python, occasional)          THE APP (every build / run)
   ┌────────────────────────────────────┐      ┌──────────────────────────────┐
   │ dataset.csv → train_keras.py → .tflite │ → │ assets/sms_classifier.tflite │
   └────────────────────────────────────┘      │   loaded once, runs per SMS  │
            (this folder)                       └──────────────────────────────┘
```

## The 4 classes (contract with the app)

Label order is fixed and must match `SmsMessageType` in
`app/.../core/ml/SmsAnalysis.kt`:

| Label                | Meaning                                   | App action       |
|----------------------|-------------------------------------------|------------------|
| `TRANSACTION_DEBIT`  | money left the account                    | import as EXPENSE |
| `TRANSACTION_CREDIT` | money entered the account                 | import as INCOME  |
| `OTP`                | one-time-password / verification code     | drop             |
| `PROMO_SPAM`         | **catch-all "do not import"**: promos, scams, phishing, loan offers, EMI/bill reminders, failed/declined txns | drop |

## Quick start

```bash
pip install -r requirements.txt   # on Colab these are preinstalled — skip this

python generate_dataset.py --per-class 10000   # → data/train.csv (+ data/test_real.csv if you added real SMS)
python train_keras.py                          # → exported/sms_classifier.tflite
cp exported/sms_classifier.tflite ../app/src/main/assets/
python evaluate.py                             # honest per-class scores on real SMS
```

Then rebuild the Android app — the new model ships with it.

**Easiest path: Google Colab.** Use `../Train_SMS_Classifier_Colab.ipynb` — upload
`ml-training.zip`, Run all, download the `.tflite`. No local Python/TF setup.

## How the dataset is built

Three layers, combined and shuffled in `generate_dataset.py`:

1. **Synthetic templates (~80%)** — `templates.py` holds 40–60 real bank-SMS
   shapes per class with `{AMT}`,`{MERCHANT}`,`{BANK}`… placeholders, filled with
   realistic values by `generators.py` (log-spaced Indian amounts, real bank
   codes, 300+ merchants, UPI handles, refs, dates).
2. **Hard negatives (~15%)** — `templates.HARD_NEGATIVES`: the look-alikes that
   break keyword matching (phishing that says *"credited"*, threats that say
   *"debited"*, OTPs that mention an amount, failed txns, EMI reminders). **This
   is the biggest lever on real-world accuracy.**
3. **Real data (~5%, the only honest test score)** — public corpora + your own
   inbox. See below.

`augment.py` then perturbs surface form (currency `Rs/INR/₹`, number grouping,
`a/c↔acct`, casing, spacing, light typos) so the model learns meaning, not spelling.

## Adding your own data (do this — it's how accuracy climbs to ~99%)

Two channels, both just CSVs with `text,label` columns:

- **`custom_data/*.csv`** — any labeled rows you want folded into *training*.
  See `example_custom.csv`. Drop files in, re-run `generate_dataset.py`.
- **`real_sms_labeled.csv`** — your real inbox messages, hand-labeled. Kept
  **separate** as the held-out **test set** so `evaluate.py` reports an honest
  number. Copy `real_sms_labeled.example.csv` → `real_sms_labeled.csv` and fill it.

**Active-learning loop** (the path to 99% on *your* messages): the app routes
low-confidence SMS to its review screen. Export the ones it got wrong, label
them, append to `custom_data/` (or the test set), retrain, re-bundle. The app's
real mistakes become next round's training data.

## Accuracy expectations (honest)

- Held-out **synthetic**: ~99% is easy.
- **Real-world at launch**: ~95%. Closing to 99% needs the active-learning loop.
- The app's **confidence threshold + review queue** safely absorb the gap — uncertain
  messages are reviewed by you, never silently mis-imported.

## Model / how inference works

Text → **hashed char-n-gram features** (`featurizer.py`: lowercase, char 3/4/5-grams,
FNV-1a into 4096 buckets, L2-normalised) → small MLP → softmax over the 4 classes.
No tokenizer/vocab file, no heavyweight runtime. Exported `.tflite` is a few hundred KB,
runs fully offline on `minSdk 28` via the plain TFLite interpreter.

**The featurizer is duplicated, on purpose, in two languages and MUST match:**
`ml-training/featurizer.py` (training) ⟷ `core/ml/SmsTextFeaturizer.kt` (on-device).
If you change one (n-gram range, bucket count, hash), change the other.

## Files

| File | Role |
|------|------|
| `templates.py` | per-class message shapes + hard negatives + fill engine |
| `generators.py` | realistic value samplers (amount, bank, merchant, vpa…) |
| `augment.py` | surface-form augmentation |
| `featurizer.py` | text → hashed feature vector (mirrors `SmsTextFeaturizer.kt`) |
| `generate_dataset.py` | builds `data/train.csv` (+ `data/test_real.csv`) |
| `train_keras.py` | Keras MLP → `exported/sms_classifier.tflite` (TF only, Colab-friendly) |
| `evaluate.py` | confusion matrix / precision-recall on real SMS (TFLite interpreter) |
| `benchmark_sklearn.py` | quick proxy score on the dataset (no TF needed) |
| `custom_data/` | drop-in training CSVs you add over time |
| `real_sms_labeled.csv` | your hand-labeled real test set (you create this) |

> Keep these in sync: `BANK_CODES` (generators.py) ⟷ `SmsBankingParser.BANK_SENDER_CODES`;
> `LABEL_ORDER` (templates.py) ⟷ `SmsMessageType`; `featurizer.py` ⟷ `SmsTextFeaturizer.kt`.
