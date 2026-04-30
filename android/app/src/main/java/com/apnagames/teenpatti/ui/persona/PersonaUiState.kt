package com.apnagames.teenpatti.ui.persona

enum class PersonaTier {
    BRONZE, SILVER, GOLD, DIAMOND;

    companion object {
        fun from(raw: String): PersonaTier = when (raw.uppercase()) {
            "SILVER"  -> SILVER
            "GOLD"    -> GOLD
            "DIAMOND" -> DIAMOND
            else      -> BRONZE
        }
    }
}

data class PersonaConfigUi(
    val tier: PersonaTier,
    val levelMin: Int,
    val levelMax: Int,
    val rewardMultiplier: Double,
    val welcomeMultiplier: Double,
    val streakMultiplier: Double,
    val piggyBankMultiplier: Double,
    val effectiveAt: String
)

data class PendingTransitionUi(
    val fromTier: PersonaTier,
    val toTier: PersonaTier,
    val triggeredBy: String,
    val effectiveAt: String,
    val applyMode: String   // "DEFERRED" or "IMMEDIATE"
)

data class PersonaUiState(
    val isLoading: Boolean = true,
    val currentTier: PersonaTier = PersonaTier.BRONZE,
    val assignedAt: String = "",
    val levelAtAssignment: Int = 0,
    val playerLevel: Int = 0,
    val config: PersonaConfigUi? = null,
    val pendingTransition: PendingTransitionUi? = null,
    val appliedTransitionCount: Int = 0,
    val errorMessage: String? = null
)
