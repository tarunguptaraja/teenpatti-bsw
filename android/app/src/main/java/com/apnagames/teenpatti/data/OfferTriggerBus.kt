package com.apnagames.teenpatti.data

import kotlinx.coroutines.channels.BufferOverflow
import kotlinx.coroutines.flow.MutableSharedFlow
import kotlinx.coroutines.flow.SharedFlow
import kotlinx.coroutines.flow.asSharedFlow

data class OfferTriggerEvent(
    val trigger: String,
    val level: Int? = null
)

object OfferTriggerBus {
    private val _events = MutableSharedFlow<OfferTriggerEvent>(
        extraBufferCapacity = 16,
        onBufferOverflow = BufferOverflow.DROP_OLDEST
    )
    val events: SharedFlow<OfferTriggerEvent> = _events.asSharedFlow()

    fun emit(trigger: String, level: Int? = null) {
        val normalized = trigger.trim().lowercase()
        if (normalized.isBlank()) return
        _events.tryEmit(OfferTriggerEvent(trigger = normalized, level = level))
    }
}

