package com.example.myexpenses.feature.home.presentation

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.example.myexpenses.core.common.Category
import com.example.myexpenses.core.common.EntrySource
import com.example.myexpenses.core.common.PendingSmsTransaction
import com.example.myexpenses.core.common.Transaction
import com.example.myexpenses.core.common.TransactionType
import com.example.myexpenses.core.data.CategoryRepository
import com.example.myexpenses.core.data.PreferencesRepository
import com.example.myexpenses.core.data.TransactionRepository
import com.example.myexpenses.core.domain.ConfirmSmsTransactionUseCase
import com.example.myexpenses.core.sms.SmsSyncService
import dagger.hilt.android.lifecycle.HiltViewModel
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch
import java.time.LocalDateTime
import javax.inject.Inject

/** One staged SMS as shown in the inbox. [category] null ⇒ needs mapping. */
data class PendingItemUi(
    val source: PendingSmsTransaction,   // original row (used on accept/delete)
    val amount: Double,
    val type: TransactionType,
    val merchant: String,
    val sender: String,
    val time: String,
    val rawSms: String,
    val category: Category?,
    val note: String,
    val receivedAt: LocalDateTime,
) {
    val id: String get() = source.id
    val mapped: Boolean get() = category != null
}

/** Per-item user edits layered over the parsed SMS. */
private data class ItemEdit(
    val type: TransactionType? = null,   // chosen Expense/Income override
    val categoryId: String? = null,      // null + touched = explicitly unmapped
    val categoryTouched: Boolean = false,
    val note: String = "",
)

data class PendingSmsState(
    val items: List<PendingItemUi> = emptyList(),
    val isScanning: Boolean = false,
    val expenseCategories: List<Category> = emptyList(),
    val incomeCategories: List<Category> = emptyList(),
    val isLoading: Boolean = true,
)

@HiltViewModel
class PendingSmsViewModel @Inject constructor(
    private val transactionRepository: TransactionRepository,
    private val preferencesRepository: PreferencesRepository,
    categoryRepository: CategoryRepository,
    private val smsSyncService: SmsSyncService,
    private val confirmSmsTransaction: ConfirmSmsTransactionUseCase,
) : ViewModel() {

    // All per-item user edits layered over the parsed defaults, in one map so
    // `combine` stays at 4 typed sources (adding more would exceed the typed
    // overload). Absence of a key ⇒ use the parser's suggestions verbatim.
    private val edits = MutableStateFlow<Map<String, ItemEdit>>(emptyMap())
    private val _isScanning = MutableStateFlow(false)

    val state: StateFlow<PendingSmsState> = combine(
        transactionRepository.getPendingSmsTransactions(),
        categoryRepository.observeById(),
        edits,
        _isScanning,
    ) { pending, byId, editMap, scanning ->
        val items = pending.map { p ->
            val edit = editMap[p.id]
            val effectiveType = edit?.type ?: p.parsedType ?: TransactionType.EXPENSE
            val effectiveCatId =
                if (edit?.categoryTouched == true) edit.categoryId else p.suggestedCategoryId
            PendingItemUi(
                source = p,
                amount = p.parsedAmount ?: 0.0,
                type = effectiveType,
                merchant = displayMerchant(p),
                sender = p.senderName,
                time = formatTime(p.receivedAt),
                rawSms = p.rawSmsBody,
                // Only surface a category that matches the effective type — after
                // a type switch the parser's suggestion may belong to the other type.
                category = effectiveCatId?.let { byId[it] }?.takeIf { it.type == effectiveType },
                note = edit?.note.orEmpty(),
                receivedAt = p.receivedAt,
            )
        }
        val all = byId.values
        PendingSmsState(
            items = items,
            isScanning = scanning,
            expenseCategories = all.filter { it.type == TransactionType.EXPENSE }.sortedBy { it.sortOrder },
            incomeCategories = all.filter { it.type == TransactionType.INCOME }.sortedBy { it.sortOrder },
            isLoading = false,
        )
    }.stateIn(
        scope = viewModelScope,
        started = SharingStarted.WhileSubscribed(5_000),
        initialValue = PendingSmsState(),
    )

    fun scan() {
        if (_isScanning.value) return
        viewModelScope.launch {
            _isScanning.value = true
            smsSyncService.syncInbox()
            _isScanning.value = false
        }
    }

    /** Switch Expense/Income for an item — clears its category (type-specific). */
    fun setType(itemId: String, type: TransactionType) {
        editItem(itemId) { it.copy(type = type, categoryId = null, categoryTouched = true) }
    }

    fun map(itemId: String, category: Category?) {
        editItem(itemId) { it.copy(categoryId = category?.id, categoryTouched = true) }
    }

    fun setNote(itemId: String, text: String) {
        editItem(itemId) { it.copy(note = text.take(120)) }
    }

    fun accept(item: PendingItemUi) {
        val category = item.category ?: return
        viewModelScope.launch {
            confirmSmsTransaction(
                pending = item.source,
                confirmedTransaction = Transaction(
                    id = item.source.id,          // stable id keeps re-scan idempotent
                    amount = item.amount,
                    type = item.type,
                    category = category,
                    note = item.note.ifBlank { item.sender },
                    source = EntrySource.SMS,
                    dateTime = item.receivedAt,
                    smsBody = item.rawSms,
                    sender = item.sender,
                ),
            )
            clearEdits(item.id)
        }
    }

    fun dismiss(itemId: String) {
        viewModelScope.launch {
            // Tombstone so the scan never re-stages this message.
            preferencesRepository.addDismissedSmsIds(listOf(itemId))
            transactionRepository.deletePendingSmsTransaction(itemId)
            clearEdits(itemId)
        }
    }

    fun clearAll() {
        viewModelScope.launch {
            // Tombstone every currently-staged id so "Clear all" is permanent.
            preferencesRepository.addDismissedSmsIds(state.value.items.map { it.id })
            transactionRepository.clearAllPendingSms()
            edits.value = emptyMap()
        }
    }

    private inline fun editItem(itemId: String, transform: (ItemEdit) -> ItemEdit) {
        val current = edits.value[itemId] ?: ItemEdit()
        edits.value = edits.value + (itemId to transform(current))
    }

    private fun clearEdits(itemId: String) {
        edits.value = edits.value - itemId
    }

    /**
     * Best-effort human title for a staged SMS. Tries to pull the real
     * merchant/payer out of the body (UPI handle, "to/from NAME"); otherwise
     * falls back to the cleaned bank/service header from the sender.
     */
    private fun displayMerchant(p: PendingSmsTransaction): String =
        extractMerchant(p.rawSmsBody) ?: cleanSender(p.senderName)

    private fun extractMerchant(body: String): String? {
        VPA_REGEX.find(body)?.groupValues?.getOrNull(1)?.let { return titleCase(it) }
        FROM_REGEX.find(body)?.groupValues?.getOrNull(1)?.let { return titleCase(it) }
        TO_REGEX.find(body)?.groupValues?.getOrNull(1)?.let { return titleCase(it) }
        return null
    }

    /**
     * Indian DLT sender IDs are typically 3-part: `[operator]-[header]-[route]`
     * (e.g. "VM-HDFCBK-S"). Strip the short leading operator code and the
     * trailing single-letter route so we keep the readable header ("HDFCBK").
     */
    private fun cleanSender(sender: String): String {
        var parts = sender.split('-').map { it.trim() }.filter { it.isNotEmpty() }
        if (parts.isEmpty()) return sender
        if (parts.size > 1 && parts.first().length <= 2) parts = parts.drop(1)   // operator prefix
        if (parts.size > 1 && parts.last().length == 1) parts = parts.dropLast(1) // route suffix
        return parts.joinToString("-").ifBlank { sender }
    }

    /** Collapse whitespace + convert SHOUTING/lowercase words to Title Case. */
    private fun titleCase(raw: String): String {
        val cleaned = raw.trim().replace(Regex("\\s+"), " ")
        if (cleaned.isEmpty()) return cleaned
        return cleaned.split(' ').joinToString(" ") { w ->
            if (w.length <= 3 && w == w.uppercase()) w   // keep short acronyms (HDFC, LIC)
            else w.lowercase().replaceFirstChar { it.uppercase() }
        }
    }

    private fun formatTime(dt: LocalDateTime): String {
        val today = LocalDateTime.now().toLocalDate()
        val date = dt.toLocalDate()
        val time = dt.format(TIME_FMT)
        return when (date) {
            today -> "Today · $time"
            today.minusDays(1) -> "Yesterday · $time"
            else -> "${dt.format(DATE_FMT)} · $time"
        }
    }

    private companion object {
        val TIME_FMT: java.time.format.DateTimeFormatter =
            java.time.format.DateTimeFormatter.ofPattern("h:mm a")
        val DATE_FMT: java.time.format.DateTimeFormatter =
            java.time.format.DateTimeFormatter.ofPattern("d MMM")

        // UPI handle before the @bank suffix: "VPA swiggy@icici" → "swiggy"
        val VPA_REGEX = Regex(
            """([A-Za-z0-9][A-Za-z0-9._-]{1,})@[A-Za-z]{2,}""",
        )
        // Credit payer: "from ACME TECHNOLOGIES PVT LTD" → "ACME TECHNOLOGIES"
        val FROM_REGEX = Regex(
            """\bfrom\s+([A-Za-z][A-Za-z0-9&.' ]{1,28}?)(?=\s+(?:pvt|ltd|on|via|ref|dated)\b|[.,]|$)""",
            RegexOption.IGNORE_CASE,
        )
        // Debit payee: "to Uber India made" / "at DMART" → merchant. "for" is
        // deliberately excluded — it over-captures ("for UPI txn to NETFLIX").
        val TO_REGEX = Regex(
            """\b(?:to|at)\s+([A-Za-z][A-Za-z0-9&.' ]{1,28}?)(?=\s+(?:on|via|ref|made|bill|dated|a/c|upi|avl|of)\b|[.,]|$)""",
            RegexOption.IGNORE_CASE,
        )
    }
}
