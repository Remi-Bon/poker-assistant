package com.pokerassistant.share

import android.content.Context
import android.content.res.Configuration
import androidx.compose.ui.graphics.toArgb
import com.pokerassistant.R
import com.pokerassistant.ui.components.CardFace
import com.pokerassistant.ui.rules.RuleCard
import com.pokerassistant.ui.rules.RulesTab
import com.pokerassistant.ui.rules.exampleBoard
import com.pokerassistant.ui.rules.flowSteps
import com.pokerassistant.ui.rules.handExamples
import com.pokerassistant.ui.rules.hardCaseCards
import com.pokerassistant.ui.rules.relanceCards
import com.pokerassistant.ui.theme.blindGradient
import kotlinx.serialization.json.JsonElement
import kotlinx.serialization.json.add
import kotlinx.serialization.json.addJsonObject
import kotlinx.serialization.json.buildJsonArray
import kotlinx.serialization.json.buildJsonObject
import kotlinx.serialization.json.put
import java.util.Locale

private const val PLACEHOLDER = "/*RULES*/null"

/** The web page, with the app's own rules texts and level colors in it: the guest's browser picks the language, not this phone. */
fun viewerPage(context: Context): ByteArray {
    val rules = buildJsonObject {
        for (language in listOf("en", "fr")) {
            val config = Configuration(context.resources.configuration).apply { setLocale(Locale.forLanguageTag(language)) }
            put(language, rulesIn(context.createConfigurationContext(config)))
        }
    }
    // Background colors of each blind level, the same as the app's.
    val gradients = buildJsonArray {
        for (level in 0..6) {
            val stops = blindGradient(level)
            add(buildJsonArray { listOf(stops.top, stops.mid, stops.bottom).forEach { add("#%06x".format(it.toArgb() and 0xFFFFFF)) } })
        }
    }
    val page = context.resources.openRawResource(R.raw.viewer).use { it.readBytes() }.toString(Charsets.UTF_8)
    return page.replace(PLACEHOLDER, rules.toString()).replace("/*GRADIENTS*/[]", gradients.toString()).toByteArray()
}

private fun rulesIn(context: Context): JsonElement {
    fun text(id: Int) = context.getString(id)
    fun texts(ids: List<Int>) = buildJsonArray { ids.forEach { add(text(it)) } }
    fun cards(faces: List<CardFace>) = buildJsonArray {
        faces.forEach { face -> add(buildJsonArray { add(face.rank); add(face.suit.symbol) }) }
    }
    fun rules(list: List<RuleCard>) = buildJsonArray {
        list.forEach { addJsonObject { put("title", text(it.title)); put("lines", texts(it.lines)) } }
    }
    return buildJsonObject {
        put("title", text(R.string.rules_title))
        put("tabs", texts(RulesTab.entries.map { it.label }))
        put("hands", buildJsonArray {
            handExamples.forEach {
                addJsonObject {
                    put("title", text(it.name)); put("lines", texts(listOf(it.definition)))
                    put("cards", cards(it.cards)); put("counted", it.counted)
                }
            }
        })
        put("flow", buildJsonArray {
            flowSteps.forEach {
                addJsonObject {
                    put("title", text(it.title)); put("lines", texts(it.lines))
                    // An empty card is the back of a private card.
                    put("cards", if (it.holeCards) buildJsonArray { repeat(2) { add(buildJsonArray { }) } } else cards(exampleBoard.take(it.board)))
                }
            }
        })
        put("raises", rules(relanceCards))
        put("hard", rules(hardCaseCards))
    }
}
