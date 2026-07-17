# assets/

`sms_classifier.tflite` is bundled here and loaded at runtime by
`core/ml/TfliteMessageClassifier`.

The file is **not committed** (it's a build artifact produced from `ml-training/`).
Generate it with:

```bash
cd ../../../../ml-training        # repo-root/ml-training
python generate_dataset.py --per-class 10000
python train.py --model mobilebert
cp exported/sms_classifier.tflite ../app/src/main/assets/
```

If the model is absent or fails to load, `TfliteMessageClassifier` fails safe:
SMS are simply not auto-imported (the app keeps working, nothing is mis-classified).
See `ml-training/README.md` for the full pipeline and the 4-class label contract.
