package com.apnagames.teenpatti.domain.model

object TableTiers {
    /** maxBet = 64 × boot, potLimit = 512 × boot. */
    fun byId(id: TableTierId): TableConfig = when (id) {
        TableTierId.BEGINNER, TableTierId.BEGINNER_AK47, TableTierId.BEGINNER_MUFLIS -> TableConfig.fromBoot("Beginner", 100)
        TableTierId.REGULAR, TableTierId.REGULAR_AK47, TableTierId.REGULAR_MUFLIS -> TableConfig.fromBoot("Regular", 500)
        TableTierId.PRO, TableTierId.PRO_AK47, TableTierId.PRO_MUFLIS -> TableConfig.fromBoot("Pro", 2_000)
        TableTierId.HIGH_STAKES, TableTierId.HIGH_STAKES_AK47, TableTierId.HIGH_STAKES_MUFLIS -> TableConfig.fromBoot("High Stakes", 5_000)
        TableTierId.PREMIUM, TableTierId.PREMIUM_AK47, TableTierId.PREMIUM_MUFLIS -> TableConfig.fromBoot("Premium", 20_000)
        TableTierId.VIP, TableTierId.VIP_AK47, TableTierId.VIP_MUFLIS -> TableConfig.fromBoot("VIP", 100_000)
    }
}
