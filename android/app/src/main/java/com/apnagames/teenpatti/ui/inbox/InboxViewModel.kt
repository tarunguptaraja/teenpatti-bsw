package com.apnagames.teenpatti.ui.inbox

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.apnagames.teenpatti.data.InboxApi
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch

class InboxViewModel : ViewModel() {

    private val _uiState = MutableStateFlow(InboxUiState())
    val uiState: StateFlow<InboxUiState> = _uiState.asStateFlow()

    init {
        loadMessages()
    }

    /** Fetches inbox messages from the server. */
    fun loadMessages() {
        viewModelScope.launch(Dispatchers.IO) {
            _uiState.update { state ->
                state.copy(
                    isLoading = state.messages.isEmpty() && state.error == null, error = null
                )
            }
            val messages = runCatching { InboxApi.fetchMessages(limit = 40) }.getOrElse { e ->
                    _uiState.update { it.copy(isLoading = false, error = e.message) }
                    return@launch
                }
            _uiState.update { it.copy(isLoading = false, messages = messages) }
        }
    }

    /** Marks a single message read and updates local state optimistically. */
    fun markRead(id: Long) {
        // Optimistic update
        _uiState.update { state ->
            state.copy(
                messages = state.messages.map { if (it.id == id) it.copy(isRead = true) else it })
        }
        viewModelScope.launch(Dispatchers.IO) {
            runCatching { InboxApi.markRead(id) }
        }
    }

    /** Marks all messages read and updates local state optimistically. */
    fun markAllRead() {
        _uiState.update { state ->
            state.copy(messages = state.messages.map { it.copy(isRead = true) })
        }
        viewModelScope.launch(Dispatchers.IO) {
            runCatching { InboxApi.markAllRead() }
        }
    }
}
