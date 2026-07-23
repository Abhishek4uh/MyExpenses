package com.example.myexpenses.feature.home.presentation

import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.example.myexpenses.core.common.Category
import com.example.myexpenses.core.common.EntrySource
import com.example.myexpenses.core.common.Transaction
import com.example.myexpenses.core.common.TransactionType
import com.example.myexpenses.core.data.CategoryRepository
import com.example.myexpenses.core.domain.AddTransactionUseCase
import dagger.hilt.android.lifecycle.HiltViewModel
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.flatMapLatest
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch
import javax.inject.Inject

@OptIn(ExperimentalCoroutinesApi::class)
@HiltViewModel
class AddTransactionViewModel @Inject constructor(
    private val addTransactionUseCase: AddTransactionUseCase,
    categoryRepository: CategoryRepository,
) : ViewModel() {

    var amountText by mutableStateOf("")
        private set
    var note by mutableStateOf("")
        private set

    private val _selectedType = MutableStateFlow(TransactionType.EXPENSE)
    val selectedTypeFlow: StateFlow<TransactionType> = _selectedType
    val selectedType: TransactionType get() = _selectedType.value

    /** Live category grid for the active type — updates instantly if the user
     *  adds a category in Settings while this screen is open. */
    val categories: StateFlow<List<Category>> = _selectedType
        .flatMapLatest { categoryRepository.observeByType(it) }
        .stateIn(
            scope = viewModelScope,
            started = SharingStarted.WhileSubscribed(5_000),
            initialValue = emptyList(),
        )

    var selectedCategory by mutableStateOf<Category?>(null)
        private set

    val canSave: Boolean
        get() = amountText.toDoubleOrNull()?.let { it > 0 } == true && selectedCategory != null

    fun onAmountChange(value: String) {
        if (value.isEmpty() || value.matches(Regex("""^\d{0,10}(\.\d{0,2})?$"""))) {
            amountText = value
        }
    }

    fun onTypeChange(type: TransactionType) {
        if (type == _selectedType.value) return
        _selectedType.value = type
        // Selection resets — the previous category belongs to the other type.
        selectedCategory = null
    }

    fun onCategoryChange(category: Category) {
        selectedCategory = category
    }

    fun onNoteChange(value: String) {
        note = value.take(120)
    }

    fun save(onSaved: () -> Unit) {
        val amount = amountText.toDoubleOrNull() ?: return
        val category = selectedCategory ?: return
        viewModelScope.launch {
            addTransactionUseCase(
                Transaction(
                    amount = amount,
                    type = selectedType,
                    category = category,
                    note = note.trim(),
                    source = EntrySource.MANUAL
                )
            )
            onSaved()
        }
    }
}
