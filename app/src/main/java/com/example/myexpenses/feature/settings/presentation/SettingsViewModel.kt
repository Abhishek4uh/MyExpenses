package com.example.myexpenses.feature.settings.presentation

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.example.myexpenses.core.common.Category
import com.example.myexpenses.core.common.TransactionType
import com.example.myexpenses.core.common.UserPreferences
import com.example.myexpenses.core.data.CategoryRepository
import com.example.myexpenses.core.data.PreferencesRepository
import com.example.myexpenses.core.data.TransactionRepository
import com.example.myexpenses.core.notification.ReminderScheduler
import com.example.myexpenses.core.sms.SmsSyncService
import dagger.hilt.android.lifecycle.HiltViewModel
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch
import javax.inject.Inject

/** One category with its lifetime total — the Data ▸ Category totals overview. */
data class CategoryStatRow(
    val category: Category,
    val transactionCount: Int,
    val totalAmount: Double,
)

@HiltViewModel
class SettingsViewModel @Inject constructor(
    private val preferencesRepository: PreferencesRepository,
    private val transactionRepository: TransactionRepository,
    private val categoryRepository: CategoryRepository,
    private val smsSyncService: SmsSyncService,
    private val reminderScheduler: ReminderScheduler,
) : ViewModel() {

    val preferences: StateFlow<UserPreferences> = preferencesRepository
        .getUserPreferences()
        .stateIn(
            scope = viewModelScope,
            started = SharingStarted.WhileSubscribed(5_000),
            initialValue = UserPreferences()
        )

    /**
     * Full category library (defaults + custom, both types) — feeds the
     * Categories row subtitle and the management screen.
     */
    val categories: StateFlow<List<Category>> = categoryRepository
        .observeAll()
        .stateIn(
            scope = viewModelScope,
            started = SharingStarted.WhileSubscribed(5_000),
            initialValue = emptyList(),
        )

    /**
     * Lifetime total + transaction count per category, sorted by amount desc —
     * feeds the Data ▸ Category totals overview. Only categories with at least
     * one transaction are surfaced so the overview stays a spend summary, not a
     * dump of the whole palette.
     */
    val categoryStats: StateFlow<List<CategoryStatRow>> = combine(
        transactionRepository.getAllTransactions(),
        categoryRepository.observeAll(),
    ) { txns, cats ->
        val byId = txns.groupBy { it.category.id }
        cats.mapNotNull { c ->
            val list = byId[c.id].orEmpty()
            if (list.isEmpty()) null
            else CategoryStatRow(c, list.size, list.sumOf { it.amount })
        }.sortedByDescending { it.totalAmount }
    }.stateIn(
        scope = viewModelScope,
        started = SharingStarted.WhileSubscribed(5_000),
        initialValue = emptyList(),
    )

    /** True when the label produced a new category; false on blank/duplicate. */
    suspend fun addCategory(type: TransactionType, label: String, emoji: String): Boolean =
        categoryRepository.add(type, label, emoji) != null

    fun deleteCategory(id: String) {
        viewModelScope.launch {
            categoryRepository.delete(id)
        }
    }

    fun toggleSmsReader(enabled: Boolean) {
        viewModelScope.launch {
            preferencesRepository.updateSmsReaderEnabled(enabled)
            if (enabled) {
                // Backfill: scan inbox for any historical bank/UPI SMS that arrived
                // before the toggle was on. Runtime receiver handles future SMS.
                smsSyncService.syncInbox()
            }
        }
    }

    fun toggleReminders(enabled: Boolean) {
        viewModelScope.launch {
            preferencesRepository.updateRemindersEnabled(enabled)
            // Persist first, then arm/disarm the AlarmManager schedules.
            // ReminderReceiver re-reads the pref on each fire so we never
            // notify after the user disabled — even races are safe.
            if (enabled) reminderScheduler.enable()
            else reminderScheduler.disable()
        }
    }

    fun updateName(name: String) {
        viewModelScope.launch {
            preferencesRepository.updateName(name.trim())
        }
    }

    fun deleteAllData() {
        viewModelScope.launch {
            transactionRepository.deleteAllTransactions()
            // Full reset — also clear the pending inbox + its suppression set so
            // SMS can re-import from scratch afterwards.
            transactionRepository.clearAllPendingSms()
            preferencesRepository.clearDismissedSmsIds()
        }
    }
}
