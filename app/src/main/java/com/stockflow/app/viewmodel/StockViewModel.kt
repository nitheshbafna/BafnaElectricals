package com.stockflow.app.viewmodel

import android.app.Application
import androidx.lifecycle.AndroidViewModel
import androidx.lifecycle.viewModelScope
import com.stockflow.app.data.Item
import com.stockflow.app.data.StockDatabase
import com.stockflow.app.ocr.DraftEntry
import com.stockflow.app.ocr.EntryParser
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.FlowPreview
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.debounce
import kotlinx.coroutines.flow.flatMapLatest
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch

@OptIn(ExperimentalCoroutinesApi::class, FlowPreview::class)
class StockViewModel(application: Application) : AndroidViewModel(application) {

    private val dao = StockDatabase.get(application).itemDao()

    private val _query = MutableStateFlow("")
    val query: StateFlow<String> = _query.asStateFlow()

    val items: StateFlow<List<Item>> = _query
        .debounce(120)
        .flatMapLatest { q -> if (q.isBlank()) dao.observeAll() else dao.search(q.trim()) }
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5_000), emptyList())

    private val _drafts = MutableStateFlow<List<DraftEntry>>(emptyList())
    val drafts: StateFlow<List<DraftEntry>> = _drafts.asStateFlow()

    private val _lastMessage = MutableStateFlow<String?>(null)
    val lastMessage: StateFlow<String?> = _lastMessage.asStateFlow()

    fun setQuery(value: String) {
        _query.value = value
    }

    fun itemFlow(id: Long) = dao.observeById(id)

    fun save(item: Item) = viewModelScope.launch {
        if (item.id == 0L) dao.insert(item.copy(updatedAt = System.currentTimeMillis()))
        else dao.update(item.copy(updatedAt = System.currentTimeMillis()))
    }

    fun delete(id: Long) = viewModelScope.launch { dao.delete(id) }

    fun adjust(id: Long, delta: Int, reason: String = "Manual adjustment") =
        viewModelScope.launch { dao.adjustAndLog(id, delta, reason) }

    fun loadDraftsFromText(text: String) {
        _drafts.value = EntryParser.parse(text)
    }

    fun updateDraft(index: Int, draft: DraftEntry) {
        _drafts.value = _drafts.value.toMutableList().also { it[index] = draft }
    }

    fun removeDraft(index: Int) {
        _drafts.value = _drafts.value.toMutableList().also { it.removeAt(index) }
    }

    fun clearDrafts() {
        _drafts.value = emptyList()
    }

    fun commitDrafts(onDone: (Int) -> Unit = {}) = viewModelScope.launch {
        val pending = _drafts.value
        pending.forEach { draft ->
            dao.upsertByIdentity(
                Item(
                    name = draft.name,
                    sku = draft.sku,
                    quantity = draft.quantity,
                    price = draft.price
                )
            )
        }
        _drafts.value = emptyList()
        _lastMessage.value = "Saved ${pending.size} entries"
        onDone(pending.size)
    }

    fun consumeMessage() {
        _lastMessage.value = null
    }
}
