package com.apnagames.teenpatti.presentation.table

import androidx.lifecycle.ViewModel
import androidx.lifecycle.ViewModelProvider
import com.apnagames.teenpatti.data.EngineProvider
import com.apnagames.teenpatti.domain.bot.BotDifficulty
import com.apnagames.teenpatti.domain.model.TableTierId

/**
 * Creates [TableViewModel] for either PvP backend engine or offline local engine,
 * depending on [EngineProvider] mode.
 */
class TableViewModelFactory(
    private val tierId: TableTierId,
    private val difficulty: BotDifficulty,
    private val autoJoin: Boolean = false,
    private val autoJoinVariation: String = "classic",
    private val privateTableId: String? = null
) : ViewModelProvider.Factory {

    @Suppress("UNCHECKED_CAST")
    override fun <T : ViewModel> create(modelClass: Class<T>): T {
        if (modelClass.isAssignableFrom(TableViewModel::class.java)) {
            val engine = if (privateTableId != null) {
                EngineProvider.engineForPrivate(privateTableId)
            } else {
                EngineProvider.engineFor(tierId, difficulty, autoJoin, autoJoinVariation)
            }
            return TableViewModel(
                engine = engine,
                mapper = TableUiMapper()
            ) as T
        }
        throw IllegalArgumentException("Unknown ViewModel class: ${modelClass.name}")
    }
}
