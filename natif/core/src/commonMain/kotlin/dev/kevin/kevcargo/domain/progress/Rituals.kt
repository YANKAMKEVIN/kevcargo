package dev.kevin.kevcargo.domain.progress

import dev.kevin.kevcargo.domain.campaign.LevelDef
import dev.kevin.kevcargo.domain.campaign.Levels
import dev.kevin.kevcargo.domain.model.Progress
import dev.kevin.kevcargo.domain.model.Streak

/** Le jour local, en jours depuis 1970 (fourni par la plateforme, figé dans les tests). */
fun interface DayClock {
    fun today(): Long
}

/** Série quotidienne : allumer la lanterne du port, une fois par jour. */
object Streaks {
    fun canLight(
        s: Streak,
        today: Long,
    ): Boolean = s.day != today

    /** Série en cours aujourd'hui (0 si un jour a été manqué). */
    fun current(
        s: Streak,
        today: Long,
    ): Int = if (s.day == today || s.day == today - 1) s.count else 0

    fun light(
        s: Streak,
        today: Long,
    ): Streak {
        if (s.day == today) return s
        val count = if (s.day == today - 1) s.count + 1 else 1
        return Streak(today, count, maxOf(s.best, count))
    }
}

/** Le quai du jour : le même pour toute la journée, tiré parmi les quais déjà ouverts au joueur. */
object DailyQuai {
    fun of(
        p: Progress,
        today: Long,
    ): LevelDef {
        val open = Levels.ALL.filter { ProgressRules.levelUnlocked(p, it) }
        if (open.isEmpty()) return Levels.FIRST
        return open[(mix(today) % open.size.toULong()).toInt()]
    }

    fun doneToday(
        p: Progress,
        today: Long,
    ): Boolean = p.daily.day == today

    /** Mélange le numéro du jour pour que deux jours voisins ne donnent pas deux quais voisins. */
    private fun mix(day: Long): ULong {
        var x = day.toULong() * 0x9E3779B97F4A7C15uL
        x = x xor (x shr 29)
        x *= 0xBF58476D1CE4E5B9uL
        return x xor (x shr 32)
    }
}
