package com.apnagames.teenpatti.ui.inbox

import com.apnagames.teenpatti.data.InboxApi

data class InboxUiState(
    val isLoading: Boolean = false,
    val messages: List<InboxApi.InboxMessage> = emptyList(),
    val error: String? = null
) {
    val unreadCount: Int get() = messages.count { !it.isRead }
    val hasUnread: Boolean get() = unreadCount > 0
}
