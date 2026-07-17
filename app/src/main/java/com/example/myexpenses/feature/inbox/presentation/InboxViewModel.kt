package com.example.myexpenses.feature.inbox.presentation

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.example.myexpenses.core.common.EntrySource
import com.example.myexpenses.core.common.ExpenseCategory
import com.example.myexpenses.core.common.PendingSmsTransaction
import com.example.myexpenses.core.common.Transaction
import com.example.myexpenses.core.common.TransactionType
import com.example.myexpenses.core.data.TransactionRepository
import com.example.myexpenses.core.domain.ConfirmSmsTransactionUseCase
import dagger.hilt.android.lifecycle.HiltViewModel
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch
import javax.inject.Inject

/**
 * Backs the Home → Inbox screen: the list of detected SMS transactions awaiting
 * the user's confirmation. Nothing has been written to the DB yet — confirming
 * an item saves it; dismissing it drops it for good.
 */
@HiltViewModel
class InboxViewModel @Inject constructor(
    private val repository: TransactionRepository,
    private val confirmSmsTransaction: ConfirmSmsTransactionUseCase,
) : ViewModel() {

    val pending: StateFlow<List<PendingSmsTransaction>> = repository
        .getPendingSmsTransactions()
        .stateIn(
            scope = viewModelScope,
            started = SharingStarted.WhileSubscribed(5_000),
            initialValue = emptyList(),
        )

    /** Confirm a pending item → write the transaction to the DB (with edits applied). */
    fun confirm(
        pending: PendingSmsTransaction,
        type: TransactionType,
        category: ExpenseCategory,
    ) {
        val amount = pending.parsedAmount ?: return
        viewModelScope.launch {
            confirmSmsTransaction(
                pending = pending,
                confirmedTransaction = Transaction(
                    id = pending.id,           // stable id → re-scan recognises it as saved
                    amount = amount,
                    type = type,
                    category = category,
                    note = pending.senderName,
                    source = EntrySource.SMS,
                    dateTime = pending.receivedAt,
                    isConfirmed = true,
                ),
            )
        }
    }

    /** Dismiss permanently — remembered so a re-scan never re-surfaces it. */
    fun dismiss(pending: PendingSmsTransaction) {
        viewModelScope.launch { repository.dismissPendingSms(pending.id) }
    }
}
