"""
Deterministic text → fixed-length feature vector (the "hashing trick").

CRITICAL: this must stay byte-for-byte identical to the Kotlin
`SmsTextFeaturizer` in the app — training and on-device inference must produce
the SAME vector for the same text, or the model sees garbage. The shared
contract is: lowercase + collapse whitespace, char n-grams (3,4,5), FNV-1a-32
hashed into NUM_BUCKETS, L2-normalised. No vocabulary file needed.
"""

from __future__ import annotations

import math
import re

NUM_BUCKETS = 4096
NGRAMS = (3, 4, 5)

_WS = re.compile(r"\s+")


def _fnv1a_32(s: str) -> int:
    h = 2166136261
    for b in s.encode("utf-8"):
        h ^= b
        h = (h * 16777619) & 0xFFFFFFFF
    return h


def _normalize(text: str) -> str:
    return _WS.sub(" ", text.strip().lower())


def featurize(text: str) -> list[float]:
    s = _normalize(text)
    vec = [0.0] * NUM_BUCKETS
    for n in NGRAMS:
        for i in range(len(s) - n + 1):
            vec[_fnv1a_32(s[i : i + n]) % NUM_BUCKETS] += 1.0
    norm = math.sqrt(sum(v * v for v in vec))
    if norm > 0.0:
        inv = 1.0 / norm
        vec = [v * inv for v in vec]
    return vec
