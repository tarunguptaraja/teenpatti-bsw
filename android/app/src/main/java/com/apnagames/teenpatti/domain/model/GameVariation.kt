package com.apnagames.teenpatti.domain.model

enum class GameVariation(val id: String, val displayName: String, val tagline: String) {
    CLASSIC("classic", "Classic",  "Standard Teen Patti"),
    AK47   ("ak47",    "AK47",     "A, K, 4, 7 are Jokers"),
    MUFLIS ("muflis",  "Muflis",   "Lowest hand wins");

    companion object {
        fun fromId(id: String?) = values().firstOrNull { it.id == id } ?: CLASSIC
    }
}
