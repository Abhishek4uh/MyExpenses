"""
Surface-form augmentation.

A model trained only on clean templates over-fits to exact spellings. These
transforms inject the formatting variety that real Indian bank SMS show — so the
classifier keys on MEANING, not on "Rs." vs "INR". Each transform fires
probabilistically; an example may receive several.
"""

from __future__ import annotations

import random
import re

# currency-token swaps (applied to the whole string)
_CURRENCY_VARIANTS = ["Rs.", "Rs", "INR", "₹", "rupees"]

_ABBREVIATIONS = [
    (r"\baccount\b", "a/c"),
    (r"\ba/c\b", "acct"),
    (r"\btransaction\b", "txn"),
    (r"\bbalance\b", "bal"),
    (r"\bAvl Bal\b", "Avbl Bal"),
    (r"\btransferred\b", "trf"),
    (r"\bReference\b", "Ref"),
    (r"\bminutes\b", "mins"),
]


def _swap_currency(text: str) -> str:
    target = random.choice(_CURRENCY_VARIANTS)
    # normalise any existing currency token to the chosen one
    text = re.sub(r"\b(Rs\.?|INR|₹|rupees)\b", target, text, flags=re.IGNORECASE)
    # word-like currencies are never glued to the digits in real SMS
    text = re.sub(r"\b(INR|rupees)(?=\d)", r"\1 ", text, flags=re.IGNORECASE)
    return text


def _swap_abbreviations(text: str) -> str:
    for pattern, repl in _ABBREVIATIONS:
        if random.random() < 0.35:
            text = re.sub(pattern, repl, text, flags=re.IGNORECASE)
    return text


def _case_noise(text: str) -> str:
    roll = random.random()
    if roll < 0.10:
        return text.upper()
    if roll < 0.18:
        return text.lower()
    return text


def _space_punct_noise(text: str) -> str:
    if random.random() < 0.15:
        text = text.replace(". ", ".")  # drop a space after period
    if random.random() < 0.15:
        text = re.sub(r"\s{1}", "  ", text, count=1)  # double a single space
    if random.random() < 0.10:
        text = text.rstrip(".")  # drop trailing period
    return text


def _light_typo(text: str) -> str:
    """Occasionally drop or duplicate one character to mimic noisy real SMS."""
    if random.random() > 0.08 or len(text) < 10:
        return text
    i = random.randint(1, len(text) - 2)
    if text[i].isalpha():
        if random.random() < 0.5:
            return text[:i] + text[i + 1 :]      # deletion
        return text[:i] + text[i] + text[i:]      # duplication
    return text


def augment(text: str) -> str:
    text = _swap_currency(text)
    text = _swap_abbreviations(text)
    text = _space_punct_noise(text)
    text = _light_typo(text)
    text = _case_noise(text)
    return text.strip()
