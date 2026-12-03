package com.regina.quizisland

import com.regina.quizisland.data.Content
import kotlinx.serialization.json.Json
import kotlinx.serialization.json.JsonObject
import kotlinx.serialization.json.jsonObject
import java.io.File

/** The real game data from src/main/assets/data, loaded once for all tests. */
object TestData {
    private val dir = File("src/main/assets/data")

    fun read(name: String): String = File(dir, name).readText(Charsets.UTF_8)

    /** Drawables are not available in a JVM test; each name gets a stable fake id. */
    val content: Content by lazy { Content.parse(::read) { name -> name.hashCode() } }

    val rules: JsonObject by lazy { Json.parseToJsonElement(read("game_rules.json")).jsonObject }
}
