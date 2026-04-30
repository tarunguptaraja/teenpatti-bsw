package com.apnagames.teenpatti.data

import android.content.Context
import com.apnagames.teenpatti.R

object TableVisualConfig {
    private const val PREFS = "table_visual_config"
    private const val KEY_BG_INDEX = "bg_index"
    private const val KEY_TABLE_INDEX = "table_index"

    private lateinit var appContext: Context

    private val bgResIds = listOf(
        R.drawable.bg1,
        R.drawable.bg2,
        R.drawable.bg3,
        R.drawable.bg4,
        R.drawable.bg5
    )

    private val tableResIds = listOf(
        R.drawable.table1,
        R.drawable.table2,
        R.drawable.table3,
        R.drawable.table4,
        R.drawable.table5
    )

    /** Avatar images mapped to player index 0 (Player A) → 9 (Player J). */
    private val avatarResIds = listOf(
        R.drawable.avatar1,
        R.drawable.avatar2,
        R.drawable.avatar3,
        R.drawable.avatar4,
        R.drawable.avatar5,
        R.drawable.avatar6,
        R.drawable.avatar7,
        R.drawable.avatar8,
        R.drawable.avatar9,
        R.drawable.avatar10
    )

    fun init(context: Context) {
        appContext = context.applicationContext
    }

    private fun prefs() = if (::appContext.isInitialized) {
        appContext.getSharedPreferences(PREFS, Context.MODE_PRIVATE)
    } else {
        null
    }

    fun selectedBgIndex(): Int    = prefs()?.getInt(KEY_BG_INDEX, 4)?.coerceIn(0, bgResIds.lastIndex) ?: 4
    fun selectedTableIndex(): Int = prefs()?.getInt(KEY_TABLE_INDEX, 4)?.coerceIn(0, tableResIds.lastIndex) ?: 4

    fun selectedBgResId(): Int    = bgResIds[selectedBgIndex()]
    fun selectedTableResId(): Int = tableResIds[selectedTableIndex()]

    /** Drawable res ID for an arbitrary background index. */
    fun bgResId(index: Int): Int = bgResIds[index.coerceIn(0, bgResIds.lastIndex)]

    /** Drawable res ID for an arbitrary table-felt index. */
    fun tableResId(index: Int): Int = tableResIds[index.coerceIn(0, tableResIds.lastIndex)]

    /** Drawable res ID for a player avatar by 0-based player index (0 = Player A … 9 = Player J). */
    fun avatarResIdFor(playerIndex: Int): Int =
        avatarResIds[playerIndex.coerceIn(0, avatarResIds.lastIndex)]

    fun bgOptionsCount(): Int    = bgResIds.size
    fun tableOptionsCount(): Int = tableResIds.size

    fun setSelectedBgIndex(index: Int) {
        val safe = index.coerceIn(0, bgResIds.lastIndex)
        prefs()?.edit()?.putInt(KEY_BG_INDEX, safe)?.apply()
    }

    fun setSelectedTableIndex(index: Int) {
        val safe = index.coerceIn(0, tableResIds.lastIndex)
        prefs()?.edit()?.putInt(KEY_TABLE_INDEX, safe)?.apply()
    }
}
