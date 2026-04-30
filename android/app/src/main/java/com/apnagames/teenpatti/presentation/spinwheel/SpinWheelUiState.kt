package com.apnagames.teenpatti.presentation.spinwheel

import com.apnagames.teenpatti.data.SpinWheelApi

enum class SpinPhase {
    Idle,      // waiting for user action
    Spinning,  // animation running (network call may still be in-flight)
    Result,    // animation done, prize overlay shown
    Error
}

data class SpinWheelUiState(
    // Config loaded from server
    val segments: List<SpinWheelApi.Segment> = emptyList(),
    val purchaseCostChips: Long = 500_000L,
    val maxAdSpinsPerDay: Int = 3,
    // Server-controlled: which single CTA to show after free spin used
    val secondarySpinType: String = "ad",  // "ad" | "iap" | "none"

    // Daily availability (from /v1/spin/status)
    val freeSpinAvailable: Boolean = false,
    val adSpinsRemaining: Int = 0,
    val canPurchase: Boolean = false,
    val nextFreeSpinAt: String = "",   // ISO-8601, shown when free spin used up

    // Spin lifecycle
    val phase: SpinPhase = SpinPhase.Idle,
    val pendingIdempotencyKey: String = "",  // UUID set before network call
    val targetSegmentIndex: Int = -1,        // -1 = server hasn't answered yet

    // Prize result (set when phase == Result)
    val wonLabel: String = "",
    val wonPrizeType: String = "",
    val wonChips: Long = 0L,
    val wonMultiplier: Double = 1.0,
    val newBalance: Long = 0L,

    // Loading / error
    val isLoading: Boolean = false,
    val errorMessage: String? = null,
    val snackMessage: String? = null
)
