package dev.kevin.kevcargo.conformance

import dev.kevin.kevcargo.domain.model.MoveResult
import kotlinx.serialization.json.Json
import kotlinx.serialization.json.JsonArray
import kotlinx.serialization.json.JsonElement
import kotlinx.serialization.json.JsonNull
import kotlinx.serialization.json.JsonObject
import kotlinx.serialization.json.boolean
import kotlinx.serialization.json.double
import kotlinx.serialization.json.int
import kotlinx.serialization.json.jsonArray
import kotlinx.serialization.json.jsonObject
import kotlinx.serialization.json.jsonPrimitive
import kotlinx.serialization.json.long
import java.io.File

/** Lecture des fixtures de conformité produites par le jeu web (natif/spec). */
object Fixtures {
    private val dir = File(System.getProperty("kev.spec") ?: "../spec")

    fun load(name: String): JsonObject = Json.parseToJsonElement(File(dir, "$name.json").readText()).jsonObject
}

val JsonElement.obj: JsonObject get() = jsonObject
val JsonElement.arr: JsonArray get() = jsonArray
val JsonElement.i: Int get() = jsonPrimitive.int
val JsonElement.l: Long get() = jsonPrimitive.long
val JsonElement.d: Double get() = jsonPrimitive.double
val JsonElement.b: Boolean get() = jsonPrimitive.boolean
val JsonElement.s: String get() = jsonPrimitive.content
val JsonElement?.isNull: Boolean get() = this == null || this is JsonNull

/** Un pas, écrit comme le fait le jeu web : « joueur|pontons|caisses|poussée », ou « x » si impossible. */
fun stepText(r: MoveResult?): String {
    if (r == null) return "x"
    val crates = r.state.crates.joinToString(",") { "${it.id}:${it.pos}:${it.kind.name.lowercase()[0]}" }
    val push = r.push?.let { "${it.id}:${it.from}:${it.to}:${it.distance}:${if (it.sank) 1 else 0}" } ?: "-"
    return "${r.state.player}|${r.state.filled}|$crates|$push"
}
