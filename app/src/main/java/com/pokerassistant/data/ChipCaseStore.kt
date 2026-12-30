package com.pokerassistant.data

import android.content.Context

/** Remembers how many chips of each value the case holds, from one game to the next. A value left empty is not in the map. */
class ChipCaseStore(context: Context) {
    private val prefs = context.getSharedPreferences("chip_case", Context.MODE_PRIVATE)

    fun load(): Map<Int, Int> = prefs.all.mapNotNull { (value, count) ->
        val chip = value.toIntOrNull()
        if (chip != null && count is Int) chip to count else null
    }.toMap()

    fun save(case: Map<Int, Int>) {
        prefs.edit().clear().apply { case.forEach { (value, count) -> putInt(value.toString(), count) } }.apply()
    }
}
