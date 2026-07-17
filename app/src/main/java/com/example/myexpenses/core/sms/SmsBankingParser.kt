package com.example.myexpenses.core.sms

import com.example.myexpenses.core.common.ExpenseCategory
import com.example.myexpenses.core.common.TransactionType

/**
 * Deterministic helpers shared by the SMS pipeline.
 *
 * Judgment (is this a real transaction? credit or debit? phishing?) now lives in
 * the on-device classifier ([com.example.myexpenses.core.ml.SmsAnalyzer]) — the
 * brittle keyword/promo/OTP lists that used to live here were removed because
 * they misread spoofed phishing SMS as expenses.
 *
 * What remains here is purely factual and stable:
 *  • [isFinancialSender] — cheap gate so non-bank senders never hit the model.
 *  • [guessCategory] — rule-based merchant→category mapping (v1; a category model
 *    head is a future upgrade).
 */
object SmsBankingParser {

    // Known bank/UPI sender codes. India uses 6-letter DLT codes prefixed with a
    // 2-letter operator id (e.g. "AD-HDFCBK"). We strip the prefix and match the
    // core code against this allow-list.
    // NOTE: keep in sync with BANK_CODES in ml-training/generators.py.
    private val BANK_SENDER_CODES = setOf(
        // Public sector banks
        "SBIINB", "SBIPSG", "SBIBNK", "SBIATM", "SBICRD", "SBICARD", "SBIUPI",
        "PNBSMS", "PNBBNK", "PNBINB", "BOBSMS", "BOBBNK", "BOBTXN", "BOIIND", "BOIBNK",
        "CANBNK", "CANARA", "UCOBNK", "UNIONB", "UBOFIN", "IOBCHN", "INDBNK", "ANDHRA",
        "CENTBK", "CBOIBK", "CORPBK", "DENABNK", "OBCBNK", "PSBSMS", "VIJBNK", "SYNBNK",
        // Private sector banks
        "HDFCBK", "HDFCCC", "HDFCBN",
        "ICICIB", "ICICI", "ICICIBANK", "ICICIT",
        "AXISBK", "AXISCC", "AXISBN",
        "KOTAKB", "KOTAKM", "KOTAK",
        "INDUSB", "INDIND",
        "YESBNK", "YESBANK",
        "FEDBNK", "FEDERAL", "RBLBNK", "RBL",
        "IDBIBANK", "IDBIBN", "IDFCFB", "IDFC",
        "DCBBNK", "DCBNK", "BANDHAN", "KARURB", "KVBANK",
        "CITIBN", "CITIBK", "CITI",
        "HSBCBK", "HSBC", "STANCH", "DEUTCH",
        // UPI / wallets
        "BHIMUPI", "UPIINB", "BHIM",
        "PAYTMB", "PAYTMP", "PAYTM",
        "GPAYIN", "GPAY", "GOOGLEPAY",
        "PHONPE", "PHONEPE", "AMZNPAY", "MOBKWIK",
        "FRECHARGE", "OLAFIN",
    )

    private val MERCHANT_CATEGORY_MAP = mapOf(
        setOf("swiggy", "zomato", "dunzo") to ExpenseCategory.ONLINE_FOOD,
        setOf("uber", "ola", "rapido", "metro", "irctc", "redbus") to ExpenseCategory.COMMUTE,
        setOf("netflix", "spotify", "amazon prime", "hotstar", "bookmyshow", "prime video") to ExpenseCategory.ENTERTAINMENT,
        setOf("hospital", "pharmacy", "medplus", "apollo", "1mg", "netmeds") to ExpenseCategory.HEALTHCARE,
        setOf("salary", "payroll", "stipend") to ExpenseCategory.SALARY,
        setOf("grocery", "groceries", "bigbasket", "blinkit", "zepto", "grofers", "dmart") to ExpenseCategory.GROCERY,
        setOf("amazon", "flipkart", "myntra", "ajio", "meesho", "nykaa") to ExpenseCategory.SHOPPING,
        setOf("zerodha", "groww", "kuvera", "upstox", "mutual fund", "sip") to ExpenseCategory.INVESTMENT,
    )

    fun isFinancialSender(address: String?): Boolean {
        if (address.isNullOrBlank()) return false
        val upper = address.uppercase()
        // Strip DLT operator prefix ("AD-", "JM-", "VM-", etc.) if present
        val core = if (upper.contains('-')) upper.substringAfter('-') else upper
        return BANK_SENDER_CODES.any { code -> core.contains(code) }
    }

    /**
     * Rule-based category from merchant keywords. Falls back to a sensible
     * default per transaction type (income → Other Income, expense → Misc).
     */
    fun guessCategory(lowerBody: String, type: TransactionType?): ExpenseCategory {
        MERCHANT_CATEGORY_MAP.forEach {(keywords,category)->
            if (keywords.any { lowerBody.contains(it) }) return category
        }
        return if (type == TransactionType.INCOME) {
            ExpenseCategory.OTHER_INCOME
        }
        else {
            ExpenseCategory.MISCELLANEOUS
        }
    }
}
