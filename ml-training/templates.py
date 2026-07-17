"""
Message-shape banks per class + the placeholder fill engine.

The 4 classes (label order is the contract with the Android app —
see SmsMessageType in core/ml/SmsAnalysis.kt and README.md):

    TRANSACTION_DEBIT   money LEFT the account  → app imports as EXPENSE
    TRANSACTION_CREDIT  money ENTERED the account → app imports as INCOME
    OTP                 one-time-password / verification → app drops
    PROMO_SPAM          NON-importable: promos, scams, phishing, loan offers,
                        reminders, failed/declined txns → app drops

PROMO_SPAM is the deliberate catch-all "do not import" bucket. The HARD_NEGATIVES
list below is what teaches the model to resist the look-alikes that defeat keyword
matching (phishing that says "credited", threats that say "debited", etc.) — this is
the single biggest lever on real-world accuracy.

Placeholders are filled by generators.py. Supported tokens:
  {AMT} {AMT_PLAIN} {MERCHANT} {PAYER} {BANK} {BANKNAME} {ACCT} {TAIL}
  {VPA} {REF} {DATE} {BAL} {OTP} {LINK} {PROMO}
"""

from __future__ import annotations

import re

import generators as g

# ─── TRANSACTION_DEBIT ───────────────────────────────────────────────────────
DEBIT = [
    "Rs.{AMT} debited from a/c {ACCT} on {DATE} towards {MERCHANT}. Avl Bal Rs.{BAL}. -{BANK}",
    "INR {AMT} spent on your {BANKNAME} Credit Card {ACCT} at {MERCHANT} on {DATE}. Avl Limit INR {BAL}",
    "Your a/c {ACCT} is debited by Rs.{AMT} on {DATE} and {MERCHANT} credited. UPI Ref {REF}. -{BANK}",
    "Sent Rs.{AMT} to {VPA} via UPI on {DATE}. UPI Ref no {REF}. -{BANK}",
    "Rs {AMT} debited via UPI to {MERCHANT} on {DATE}. UPI:{REF}. Not you? Call your bank. -{BANK}",
    "Dear Customer, Rs.{AMT} withdrawn from a/c {ACCT} at ATM on {DATE}. Avl Bal Rs.{BAL}. -{BANK}",
    "Acct {ACCT} debited Rs.{AMT} on {DATE}; UPI/{REF}/{MERCHANT}. Avl Bal Rs.{BAL}",
    "Paid Rs.{AMT} to {MERCHANT} from {BANKNAME}. UPI Ref: {REF} on {DATE}",
    "Thank you for using {BANKNAME} Debit Card {ACCT} for Rs.{AMT} at {MERCHANT} on {DATE}",
    "Rs.{AMT} has been debited from your account {ACCT} for {MERCHANT}. Avbl bal: Rs.{BAL}. -{BANK}",
    "Amt Sent Rs.{AMT} From {BANKNAME} A/C {ACCT} To {VPA} On {DATE} Ref {REF}",
    "Transaction of Rs.{AMT} done on your {BANKNAME} card at {MERCHANT} on {DATE}. Avl bal Rs.{BAL}",
    "Rs.{AMT} transferred from a/c {ACCT} to {PAYER} on {DATE}. Ref {REF}. -{BANK}",
    "Your payment of Rs.{AMT} to {MERCHANT} is successful. UPI Ref {REF}. -{BANK}",
    "Card ending {TAIL} used for Rs.{AMT} at {MERCHANT} on {DATE}. -{BANKNAME}",
]

# ─── TRANSACTION_CREDIT ──────────────────────────────────────────────────────
CREDIT = [
    "Rs.{AMT} credited to a/c {ACCT} on {DATE}. Avl Bal Rs.{BAL}. -{BANK}",
    "INR {AMT} credited to your a/c {ACCT} by {PAYER} on {DATE}. -{BANK}",
    "Your a/c {ACCT} is credited with Rs.{AMT} on {DATE}. UPI Ref {REF}. -{BANK}",
    "Received Rs.{AMT} from {VPA} via UPI on {DATE}. UPI Ref {REF}. -{BANK}",
    "Salary of Rs.{AMT} credited to a/c {ACCT} on {DATE}. -{BANK}",
    "Rs.{AMT} deposited to a/c {ACCT} on {DATE}. Avl Bal Rs.{BAL}. -{BANK}",
    "NEFT of Rs.{AMT} from {PAYER} credited to a/c {ACCT}. Ref {REF}. -{BANK}",
    "You have received a refund of Rs.{AMT} from {MERCHANT} on {DATE}. -{BANK}",
    "Rs.{AMT} cashback credited to your {BANKNAME} a/c {ACCT} on {DATE}",
    "Interest of Rs.{AMT} credited to a/c {ACCT} on {DATE}. -{BANK}",
    "IMPS/{REF} Rs.{AMT} credited to a/c {ACCT} from {PAYER} on {DATE}. -{BANK}",
    "Your a/c {ACCT} credited Rs.{AMT} on {DATE} by UPI from {VPA}. Avl Bal Rs.{BAL}",
    "Amt Received Rs.{AMT} in {BANKNAME} A/C {ACCT} on {DATE} Ref {REF}",
    "Dividend of Rs.{AMT} credited to a/c {ACCT} on {DATE}. -{BANK}",
]

# ─── OTP ─────────────────────────────────────────────────────────────────────
OTP = [
    "{OTP} is your OTP for transaction of Rs.{AMT} at {MERCHANT}. Valid 10 mins. Do not share. -{BANK}",
    "Use OTP {OTP} to authorize payment of Rs.{AMT}. Never share your OTP. -{BANK}",
    "{OTP} is your one time password (OTP). Do not share with anyone. -{BANK}",
    "Your verification code is {OTP}. -{BANK}",
    "OTP for your {BANKNAME} txn of Rs {AMT} is {OTP}. Valid 5 min",
    "Dear customer, {OTP} is your OTP to login to {BANKNAME}. Do not disclose",
    "{OTP} is the OTP to add {VPA} as a payee. Valid for 15 mins. -{BANK}",
    "{OTP} is your secure code for Rs.{AMT} payment to {MERCHANT}. Do not share. -{BANK}",
    "Your one time password for {BANKNAME} NetBanking is {OTP}. Confidential.",
]

# ─── PROMO_SPAM (offers, scams, phishing) ────────────────────────────────────
PROMO = [
    "Congratulations! You are pre-approved for a personal loan of Rs.{AMT}. Apply now: {LINK} -{PROMO}",
    "Get instant loan up to Rs.{AMT} at low interest. Apply: {LINK} -{PROMO}",
    "Flat 50% OFF + Rs.{AMT} cashback at {MERCHANT}! Shop now {LINK}",
    "WIN Rs.{AMT}! You are selected in our lucky draw. Claim here: {LINK}",
    "Recharge now & get Rs.{AMT} cashback. Offer valid today only. {LINK}",
    "Upgrade your {BANKNAME} card & get Rs.{AMT} reward points. Click {LINK}",
    "Invest Rs.{AMT} & earn 15% p.a. guaranteed returns! Limited offer {LINK}",
    "Buy now pay later! Get a credit limit of Rs.{AMT} instantly. {LINK}",
    "Lowest price ever! {MERCHANT} sale starts now. Extra Rs.{AMT} off. {LINK}",
    "Your {MERCHANT} order is eligible for Rs.{AMT} voucher. Grab now {LINK}",
    "Open a Fixed Deposit & earn up to Rs.{AMT} extra interest. Visit {LINK} -{PROMO}",
    "Exclusive deal! Subscribe & save Rs.{AMT} on your next purchase. {LINK}",
]

# ─── HARD NEGATIVES — labeled PROMO_SPAM ─────────────────────────────────────
# These are the look-alikes that contain transactional verbs/amounts but must
# NOT be imported. They are the antidote to the current keyword-matching bug.
HARD_NEGATIVES = [
    # Phishing that uses "credit/credited"
    "Your a/c is eligible for Rs.{AMT} credit. Apply now {LINK}",
    "Rs.{AMT} will be credited to your wallet on first recharge! Click {LINK}",
    "Dear customer, your loan of Rs.{AMT} is approved & will be credited today! {LINK}",
    "Get Rs.{AMT} credited instantly! Just complete KYC at {LINK}",
    # Threat / fear scams that use "debit/debited"
    "Alert: Rs.{AMT} will be debited unless you update KYC now. Verify: {LINK}",
    "Your account will be debited Rs.{AMT} for inactivity. Avoid charges: {LINK}",
    "URGENT: Rs.{AMT} debit attempted. If not you, click {LINK} to block",
    "Your {BANKNAME} a/c is blocked. Rs.{AMT} on hold. Re-activate at {LINK}",
    # Reminders / future events (not a completed transaction)
    "Reminder: Your EMI of Rs.{AMT} is due on {DATE}. Pay now to avoid penalty",
    "Your credit card bill of Rs.{AMT} is due on {DATE}. Pay via {LINK}",
    "Auto-pay mandate of Rs.{AMT} for {MERCHANT} set up successfully",
    "Your {MERCHANT} subscription of Rs.{AMT} renews on {DATE}",
    # Failed / declined (no money moved)
    "Transaction of Rs.{AMT} at {MERCHANT} could not be processed. Please retry",
    "Your payment of Rs.{AMT} to {VPA} has FAILED. Amount not debited",
    "Rs.{AMT} transaction declined due to insufficient balance",
    # Promo cashback vs real cashback (contrast with the CREDIT 'cashback' line)
    "WIN Rs.{AMT} cashback! Pay any bill on {MERCHANT} & get rewarded. {LINK}",
]

CLASSES = {
    "TRANSACTION_DEBIT": DEBIT,
    "TRANSACTION_CREDIT": CREDIT,
    "OTP": OTP,
    "PROMO_SPAM": PROMO + HARD_NEGATIVES,
}

# label order used everywhere (must match SmsMessageType enum ordinal usage)
LABEL_ORDER = ["TRANSACTION_DEBIT", "TRANSACTION_CREDIT", "OTP", "PROMO_SPAM"]

_TOKEN = re.compile(r"\{([A-Z_]+)\}")

_FILLERS = {
    "AMT": lambda: g.indian_comma(g.amount()),
    "AMT_PLAIN": lambda: g.plain_number(g.amount()),
    "MERCHANT": g.merchant,
    "PAYER": g.payer,
    "BANK": g.bank,
    "BANKNAME": g.bank_name,
    "ACCT": g.account_masked,
    "TAIL": g.account_tail,
    "VPA": g.vpa,
    "REF": g.ref_no,
    "DATE": g.date_str,
    "BAL": g.balance,
    "OTP": g.otp_code,
    "LINK": g.short_link,
    "PROMO": g.promo_brand,
}


def fill(template: str) -> str:
    """Replace every {TOKEN} with a freshly sampled realistic value."""

    def repl(match: "re.Match[str]") -> str:
        key = match.group(1)
        filler = _FILLERS.get(key)
        return filler() if filler else match.group(0)

    return _TOKEN.sub(repl, template)
