"""
Realistic value samplers for synthetic bank-SMS generation.

Every generator returns ONE plausible value for a template placeholder.
Values are sampled to mirror real-world distributions (log-spaced amounts,
Indian comma grouping, real bank codes, common merchants, UPI handles, etc.)
so the trained classifier sees the same surface variety it will meet on-device.
"""

from __future__ import annotations

import math
import random
import string

# ─── Banks (mirrors the app's BANK_SENDER_CODES allow-list) ──────────────────
# Keep this in sync with SmsBankingParser.BANK_SENDER_CODES so the model trains
# on the exact senders the app actually accepts.
BANK_CODES = [
    "SBIINB", "SBIPSG", "SBIBNK", "SBICRD", "SBIUPI",
    "PNBSMS", "PNBBNK", "BOBTXN", "BOBBNK", "CANBNK", "UNIONB", "IOBCHN",
    "HDFCBK", "HDFCBN", "ICICIB", "ICICIT", "AXISBK", "AXISBN",
    "KOTAKB", "KOTAK", "INDUSB", "YESBNK", "FEDBNK", "RBLBNK",
    "IDFCFB", "IDBIBN", "BANDHAN", "CITIBK", "HSBCBK",
    "BHIMUPI", "PAYTMB", "GPAYIN", "PHONPE", "AMZNPAY", "MOBKWIK",
]

# Spoken/branded bank names (used inside message bodies, not as sender codes)
BANK_NAMES = [
    "HDFC Bank", "SBI", "ICICI Bank", "Axis Bank", "Kotak", "PNB",
    "Yes Bank", "IDFC FIRST", "Federal Bank", "RBL Bank", "Bank of Baroda",
    "Canara Bank", "Union Bank", "IndusInd",
]

# ─── Merchants by category (drives both realism and category coverage) ───────
MERCHANTS = [
    # food delivery / dine-in
    "SWIGGY", "ZOMATO", "Dominos", "McDonalds", "KFC", "Starbucks", "Behrouz",
    # commute
    "UBER", "OLA", "RAPIDO", "IRCTC", "RedBus", "Namma Metro", "DMRC",
    # entertainment
    "NETFLIX", "Spotify", "Hotstar", "BookMyShow", "PVR Cinemas", "Amazon Prime",
    # grocery / quick-commerce
    "BIGBASKET", "Blinkit", "Zepto", "DMart", "Reliance Fresh", "JioMart",
    # shopping
    "AMAZON", "Flipkart", "Myntra", "AJIO", "Nykaa", "Meesho", "Croma",
    # healthcare
    "Apollo Pharmacy", "1MG", "NetMeds", "PharmEasy", "MedPlus", "Practo",
    # utilities / bills
    "Airtel", "Jio", "Vi", "BESCOM", "Tata Power", "Adani Electricity",
    # investment
    "Zerodha", "Groww", "Upstox", "Kuvera", "INDmoney",
    # generic payees
    "AMAZON PAY", "Paytm", "PhonePe", "Mr Sharma", "Kirana Store", "Cafe Coffee Day",
]

# Common employer / payer names for credit (salary, transfers)
PAYERS = [
    "ACME TECHNOLOGIES", "INFOSYS LTD", "TCS", "WIPRO", "ACCENTURE",
    "RAJESH KUMAR", "PRIYA SHARMA", "FREELANCE CLIENT", "ABC PVT LTD",
]

UPI_HANDLES = ["okhdfcbank", "oksbi", "okicici", "okaxis", "ybl", "paytm", "apl", "ibl"]

# Loan/promo brands (for PROMO_SPAM realism)
PROMO_BRANDS = ["KreditBee", "MoneyTap", "CASHe", "PaySense", "Navi", "Bajaj Finserv"]


def amount(min_v: float = 10.0, max_v: float = 1_000_000.0) -> float:
    """Log-uniform amount so ₹50 and ₹5,00,000 are both well represented."""
    lo, hi = math.log(min_v), math.log(max_v)
    val = math.exp(random.uniform(lo, hi))
    # 60% whole rupees, 40% with paise
    if random.random() < 0.6:
        return float(round(val))
    return round(val, 2)


def indian_comma(value: float) -> str:
    """Format a number in the Indian grouping system: 1,00,000.50"""
    neg = value < 0
    value = abs(value)
    whole = int(value)
    frac = round(value - whole, 2)
    s = str(whole)
    if len(s) > 3:
        last3 = s[-3:]
        rest = s[:-3]
        # group the rest in pairs
        parts = []
        while len(rest) > 2:
            parts.insert(0, rest[-2:])
            rest = rest[:-2]
        if rest:
            parts.insert(0, rest)
        s = ",".join(parts) + "," + last3
    if frac > 0:
        s += f".{int(round(frac * 100)):02d}"
    return ("-" if neg else "") + s


def plain_number(value: float) -> str:
    """Un-grouped number: 100000.50 — used by the augmenter for variety."""
    if value == int(value):
        return str(int(value))
    return f"{value:.2f}"


def bank() -> str:
    return random.choice(BANK_CODES)


def bank_name() -> str:
    return random.choice(BANK_NAMES)


def merchant() -> str:
    return random.choice(MERCHANTS)


def payer() -> str:
    return random.choice(PAYERS)


def account_tail() -> str:
    return f"{random.randint(0, 9999):04d}"


def account_masked() -> str:
    style = random.choice(["XX{t}", "XXXX{t}", "****{t}", "x{t}", "ending {t}"])
    return style.format(t=account_tail())


def vpa() -> str:
    name = random.choice(
        ["rahul", "priya", "amit.k", "store123", "merchant", "9876543210", "anjali99"]
    )
    return f"{name}@{random.choice(UPI_HANDLES)}"


def ref_no() -> str:
    style = random.random()
    if style < 0.4:
        return str(random.randint(100000000000, 999999999999))  # 12-digit UTR
    if style < 0.7:
        return "".join(random.choices(string.digits, k=random.randint(9, 11)))
    return "".join(random.choices(string.ascii_uppercase + string.digits, k=random.randint(10, 14)))


def date_str() -> str:
    d = random.randint(1, 28)
    m = random.randint(1, 12)
    y = random.choice(["24", "25", "2024", "2025"])
    months = ["Jan", "Feb", "Mar", "Apr", "May", "Jun", "Jul", "Aug", "Sep", "Oct", "Nov", "Dec"]
    if d % 10 == 1 and d != 11:
        suffix = "st"
    elif d % 10 == 2 and d != 12:
        suffix = "nd"
    elif d % 10 == 3 and d != 13:
        suffix = "rd"
    else:
        suffix = "th"
    fmt = random.choice(
        [
            f"{d:02d}-{m:02d}-{y}",
            f"{d:02d}/{m:02d}/{y}",
            f"{d:02d}-{months[m-1]}-{y}",
            f"{d}{suffix} {months[m-1]}",
        ]
    )
    return fmt


def balance() -> str:
    return indian_comma(amount(500, 2_000_000))


def otp_code() -> str:
    return "".join(random.choices(string.digits, k=random.choice([4, 6])))


def short_link() -> str:
    domain = random.choice(["bit.ly", "tinyurl.com", "rb.gy", "cutt.ly", "t.ly"])
    slug = "".join(random.choices(string.ascii_letters + string.digits, k=random.randint(5, 7)))
    return f"http://{domain}/{slug}"


def promo_brand() -> str:
    return random.choice(PROMO_BRANDS)
