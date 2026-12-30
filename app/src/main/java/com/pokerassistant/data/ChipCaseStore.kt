package com.pokerassistant.data

import android.content.Context
import com.pokerassistant.domain.CHIP_VALUES

/** Remembers how many chips of each value the case holds, from one game to the next. */
class ChipCaseStore(context: Context) {
    private val prefs = context.getSharedPreferences("chip_case", Context.MODE_PRIVATE)

    fun load(): Map<Int, Int> = CHIP_VALUES.associateWith { prefs.getInt(it.toString(), 0) }

    fun save(case: Map<Int, Int>) {
        prefs.edit().apply { case.forEach { (value, count) -> putInt(value.toString(), count) } }.apply()
    }
}
