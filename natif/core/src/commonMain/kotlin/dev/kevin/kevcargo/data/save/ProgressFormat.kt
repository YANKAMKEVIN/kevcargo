package dev.kevin.kevcargo.data.save

import dev.kevin.kevcargo.domain.campaign.Levels
import dev.kevin.kevcargo.domain.campaign.Worlds
import dev.kevin.kevcargo.domain.game.SavedSession
import dev.kevin.kevcargo.domain.game.Session
import dev.kevin.kevcargo.domain.model.Daily
import dev.kevin.kevcargo.domain.model.GameSettings
import dev.kevin.kevcargo.domain.model.Progress
import dev.kevin.kevcargo.domain.model.QuaiRecord
import dev.kevin.kevcargo.domain.model.Stats
import dev.kevin.kevcargo.domain.model.Streak
import dev.kevin.kevcargo.domain.progress.Port
import dev.kevin.kit.save.Lenient
import dev.kevin.kit.save.SaveFormat
import kotlinx.serialization.json.JsonArray
import kotlinx.serialization.json.JsonElement
import kotlinx.serialization.json.JsonNull
import kotlinx.serialization.json.JsonObject
import kotlinx.serialization.json.JsonPrimitive
import kotlinx.serialization.json.buildJsonArray
import kotlinx.serialization.json.buildJsonObject
import kotlinx.serialization.json.put
import kotlinx.serialization.json.putJsonObject

/**
 * Sauvegarde de Kevcargo natif (v3). Les versions 1 et 2 sont celles du jeu web : une sauvegarde web
 * se charge telle quelle (migrations 1 → 2 → 3), avec le même nettoyage champ par champ.
 * La v3 ajoute la série quotidienne, le quai du jour, les cargos fêtés, l'apprentissage et la partie en cours.
 */
object ProgressFormat : SaveFormat<Progress> {
    override val version: Int = 3

    private val DEFAULTS = GameSettings()
    private const val MAX_COUNT = 1_000_000L
    private const val MAX_STAT = 1_000_000_000_000L
    private const val MAX_SAFE_INTEGER = 9_007_199_254_740_991L
    private const val MAX_DAY = 10_000_000L

    override val migrations: Map<Int, (JsonObject) -> JsonObject> =
        mapOf(
            // Prototype web : liste des quais terminés + son on/off.
            1 to { raw ->
                val done = (raw["done"] as? JsonArray).orEmpty().mapNotNull(Lenient::string)
                val off = Lenient.bool(raw["sound"], true).not()
                buildJsonObject {
                    putJsonObject("quais") {
                        for (id in done) {
                            putJsonObject(id) {
                                put("bestMoves", 0)
                                put("bestPushes", 0)
                                put("stars", 1)
                                put("hints", 0)
                            }
                        }
                    }
                    putJsonObject("settings") {
                        put("music", if (off) 0.0 else DEFAULTS.music)
                        put("sfx", if (off) 0.0 else DEFAULTS.sfx)
                    }
                }
            },
            // Jeu web v2 : mêmes champs, les nouveautés de la v3 prennent leurs valeurs par défaut.
            2 to { raw -> raw },
        )

    override fun default(): Progress = Progress()

    override fun sanitize(raw: JsonObject): Progress {
        val quais = LinkedHashMap<String, QuaiRecord>()
        for ((id, rec) in (raw["quais"] as? JsonObject).orEmpty()) {
            val r = rec as? JsonObject ?: continue
            if (Levels.byId(id) == null) continue
            quais[id] =
                QuaiRecord(
                    bestMoves = Lenient.int(r["bestMoves"], 0, MAX_COUNT, 0).toInt(),
                    bestPushes = Lenient.int(r["bestPushes"], 0, MAX_COUNT, 0).toInt(),
                    stars = Lenient.int(r["stars"], 1, 3, 1).toInt(),
                    hints = Lenient.int(r["hints"], 0, MAX_COUNT, 0).toInt(),
                )
        }
        val worlds = Worlds.ALL.map { it.id }
        val last = Lenient.string(raw["last"])?.takeIf { Levels.byId(it) != null }
        return Progress(
            quais = quais,
            settings = settings(raw["settings"] as? JsonObject),
            stats = stats(raw["stats"] as? JsonObject),
            introsSeen = (raw["introsSeen"] as? JsonArray).orEmpty().mapNotNull { Lenient.integer(it)?.toInt() }.filter { it in worlds },
            last = last,
            endingSeen = Lenient.isTrue(raw["endingSeen"]),
            writes = Lenient.int(raw["writes"], 0, MAX_SAFE_INTEGER, 0),
            streak = streak(raw["streak"] as? JsonObject),
            daily = daily(raw["daily"] as? JsonObject),
            cargosSeen = Lenient.int(raw["cargosSeen"], 0, Port.CARGOS.size.toLong(), 0).toInt(),
            coachDone = Lenient.isTrue(raw["coachDone"]) || quais.isNotEmpty(),
            current = current(raw["current"] as? JsonObject),
        )
    }

    private fun settings(s: JsonObject?): GameSettings =
        GameSettings(
            music = Lenient.num(s?.get("music"), 0.0, 1.0, DEFAULTS.music),
            sfx = Lenient.num(s?.get("sfx"), 0.0, 1.0, DEFAULTS.sfx),
            haptics = Lenient.bool(s?.get("haptics"), DEFAULTS.haptics),
            reducedMotion = Lenient.bool(s?.get("reducedMotion"), DEFAULTS.reducedMotion),
            dpad = Lenient.bool(s?.get("dpad"), DEFAULTS.dpad),
        )

    private fun stats(s: JsonObject?): Stats =
        Stats(
            moves = Lenient.int(s?.get("moves"), 0, MAX_STAT, 0),
            pushes = Lenient.int(s?.get("pushes"), 0, MAX_STAT, 0),
            undos = Lenient.int(s?.get("undos"), 0, MAX_STAT, 0),
            sunk = Lenient.int(s?.get("sunk"), 0, MAX_STAT, 0),
        )

    private fun streak(s: JsonObject?): Streak {
        val count = Lenient.int(s?.get("count"), 0, MAX_COUNT, 0).toInt()
        val day = Lenient.int(s?.get("day"), -1, MAX_DAY, -1)
        if (day < 0 || count == 0) return Streak()
        return Streak(day, count, maxOf(count, Lenient.int(s?.get("best"), 0, MAX_COUNT, 0).toInt()))
    }

    private fun daily(s: JsonObject?): Daily =
        Daily(Lenient.int(s?.get("day"), -1, MAX_DAY, -1), Lenient.int(s?.get("done"), 0, MAX_COUNT, 0).toInt())

    /** Une partie en cours incohérente (quai inconnu, pas impossibles, quai déjà rangé) est oubliée. */
    private fun current(s: JsonObject?): SavedSession? {
        val def = Lenient.string(s?.get("id"))?.let(Levels::byId) ?: return null
        val trail = Lenient.string(s?.get("trail")) ?: return null
        if (trail.length > SavedSession.MAX_TRAIL) return null
        val saved = SavedSession(def.id, trail, Lenient.int(s?.get("hints"), 0, MAX_COUNT, 0).toInt())
        return Session.resume(def, saved)?.saved()
    }

    override fun encode(data: Progress): String =
        buildJsonObject {
            put("version", version)
            putJsonObject("quais") {
                for ((id, r) in data.quais) {
                    putJsonObject(id) {
                        put("bestMoves", r.bestMoves)
                        put("bestPushes", r.bestPushes)
                        put("stars", r.stars)
                        put("hints", r.hints)
                    }
                }
            }
            putJsonObject("settings") {
                put("music", data.settings.music)
                put("sfx", data.settings.sfx)
                put("haptics", data.settings.haptics)
                put("reducedMotion", data.settings.reducedMotion)
                put("dpad", data.settings.dpad)
            }
            putJsonObject("stats") {
                put("moves", data.stats.moves)
                put("pushes", data.stats.pushes)
                put("undos", data.stats.undos)
                put("sunk", data.stats.sunk)
            }
            put("introsSeen", buildJsonArray { data.introsSeen.forEach { add(JsonPrimitive(it)) } })
            put("last", data.last?.let(::JsonPrimitive) ?: JsonNull)
            put("endingSeen", data.endingSeen)
            put("writes", data.writes)
            putJsonObject("streak") {
                put("day", data.streak.day)
                put("count", data.streak.count)
                put("best", data.streak.best)
            }
            putJsonObject("daily") {
                put("day", data.daily.day)
                put("done", data.daily.done)
            }
            put("cargosSeen", data.cargosSeen)
            put("coachDone", data.coachDone)
            put("current", data.current?.let(::session) ?: JsonNull)
        }.toString()

    private fun session(s: SavedSession): JsonElement =
        buildJsonObject {
            put("id", s.levelId)
            put("trail", s.trail)
            put("hints", s.hints)
        }
}
