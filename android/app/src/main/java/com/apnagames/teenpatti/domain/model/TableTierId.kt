package com.apnagames.teenpatti.domain.model

enum class TableTierId {
    BEGINNER,   // boot 100
    REGULAR,    // boot 500
    PRO,        // boot 2,000
    HIGH_STAKES,// boot 5,000
    PREMIUM,    // boot 20,000
    VIP,        // boot 100,000
    BEGINNER_AK47,
    REGULAR_AK47,
    PRO_AK47,
    HIGH_STAKES_AK47,
    PREMIUM_AK47,
    VIP_AK47,
    BEGINNER_MUFLIS,
    REGULAR_MUFLIS,
    PRO_MUFLIS,
    HIGH_STAKES_MUFLIS,
    PREMIUM_MUFLIS,
    VIP_MUFLIS;

    val variation: GameVariation
        get() = when {
            name.endsWith("_AK47")   -> GameVariation.AK47
            name.endsWith("_MUFLIS") -> GameVariation.MUFLIS
            else                     -> GameVariation.CLASSIC
        }
}
