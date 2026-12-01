package dev.kevin.kevcargo.domain.usecase

import dev.kevin.kevcargo.domain.campaign.LevelDef
import dev.kevin.kevcargo.domain.campaign.Levels
import dev.kevin.kevcargo.domain.game.Session
import dev.kevin.kevcargo.domain.model.Daily
import dev.kevin.kevcargo.domain.model.GameSettings
import dev.kevin.kevcargo.domain.model.Progress
import dev.kevin.kevcargo.domain.model.QuaiRecord
import dev.kevin.kevcargo.domain.model.Stats
import dev.kevin.kevcargo.domain.progress.Cargo
import dev.kevin.kevcargo.domain.progress.DailyQuai
import dev.kevin.kevcargo.domain.progress.DayClock
import dev.kevin.kevcargo.domain.progress.Port
import dev.kevin.kevcargo.domain.progress.PortState
import dev.kevin.kevcargo.domain.progress.ProgressRules
import dev.kevin.kevcargo.domain.progress.Streaks
import dev.kevin.kevcargo.domain.repository.ProgressRepository
import kotlinx.coroutines.flow.StateFlow

class ObserveProgressUseCase(
    private val repo: ProgressRepository,
) {
    operator fun invoke(): StateFlow<Progress> = repo.progress
}

/** Ouvre un quai : reprend la partie enregistrée sur ce quai s'il y en a une, et le note comme dernier quai ouvert. */
class OpenLevelUseCase(
    private val repo: ProgressRepository,
) {
    operator fun invoke(def: LevelDef): Session {
        val saved = repo.progress.value.current
        val session = saved?.let { Session.resume(def, it) } ?: Session(def)
        repo.update { it.copy(last = def.id, current = session.saved().takeIf { s -> s.trail.isNotEmpty() }) }
        return session
    }
}

/** Garde la partie en cours (et ses compteurs) pour la reprendre après fermeture. */
class SaveSessionUseCase(
    private val repo: ProgressRepository,
) {
    operator fun invoke(
        session: Session,
        stats: Stats = Stats(),
    ): Boolean =
        repo.update {
            it.copy(
                current = session.saved().takeIf { s -> s.trail.isNotEmpty() && !session.solved },
                stats = it.stats + stats,
            )
        }
}

/** Bilan d'un quai rangé, une fois enregistré. */
data class WinSummary(
    val record: QuaiRecord,
    /** Étoiles de cette partie (le record peut en garder plus). */
    val stars: Int,
    val improved: Boolean,
    val first: Boolean,
    /** État du chargement après ce quai. */
    val port: PortState,
    /** Cargo qui vient de partir grâce à ce quai, ou null. */
    val departure: Cargo?,
    /** Ce quai était le quai du jour, rangé pour la première fois aujourd'hui. */
    val dailyDone: Boolean,
    val next: LevelDef?,
    /** Tous les quais de la nuit sont rangés et la fin n'a pas encore été montrée. */
    val ending: Boolean,
)

/** Enregistre un quai rangé : record, étoiles, conteneur chargé, départ de cargo, quai du jour. */
class RecordWinUseCase(
    private val repo: ProgressRepository,
    private val clock: DayClock,
) {
    operator fun invoke(
        session: Session,
        stats: Stats = Stats(),
    ): WinSummary {
        val def = session.def
        val today = clock.today()
        var summary: WinSummary? = null
        repo.update { p0 ->
            val isDaily = DailyQuai.of(p0, today).id == def.id && !DailyQuai.doneToday(p0, today)
            val win = ProgressRules.recordWin(p0, def.id, session.moves, session.pushes, def.optimal.size, session.hints)
            val before = Port.state(p0)
            val after = Port.state(win.progress)
            val departure = Port.CARGOS.getOrNull(before.departed)?.takeIf { after.departed > before.departed }
            val p =
                win.progress.copy(
                    current = null,
                    stats = p0.stats + stats,
                    daily = if (isDaily) Daily(today, p0.daily.done + 1) else p0.daily,
                    coachDone = true,
                )
            val earned = ProgressRules.starsFor(session.moves, def.optimal.size).let { if (session.hints > 0) minOf(2, it) else it }
            summary =
                WinSummary(
                    record = win.record,
                    stars = earned,
                    improved = win.improved,
                    first = win.first,
                    port = after,
                    departure = departure,
                    dailyDone = isDaily,
                    next = Levels.next(def.id),
                    ending = ProgressRules.allDone(p) && !p.endingSeen,
                )
            p
        }
        return checkNotNull(summary)
    }
}

class UpdateSettingsUseCase(
    private val repo: ProgressRepository,
) {
    operator fun invoke(transform: (GameSettings) -> GameSettings): Boolean = repo.update { it.copy(settings = transform(it.settings)) }
}

class MarkIntroSeenUseCase(
    private val repo: ProgressRepository,
) {
    operator fun invoke(world: Int): Boolean =
        repo.update { if (world in it.introsSeen) it else it.copy(introsSeen = it.introsSeen + world) }
}

class MarkEndingSeenUseCase(
    private val repo: ProgressRepository,
) {
    operator fun invoke(): Boolean = repo.update { it.copy(endingSeen = true) }
}

/** Les départs de cargo ont été fêtés : ne plus les rejouer. */
class MarkCargosSeenUseCase(
    private val repo: ProgressRepository,
) {
    operator fun invoke(): Boolean = repo.update { it.copy(cargosSeen = Port.state(it).departed) }
}

/** Le rituel du jour : allumer la lanterne du port prolonge la série. Renvoie vrai si elle vient d'être allumée. */
class LightLanternUseCase(
    private val repo: ProgressRepository,
    private val clock: DayClock,
) {
    operator fun invoke(): Boolean {
        val today = clock.today()
        if (!Streaks.canLight(repo.progress.value.streak, today)) return false
        repo.update { it.copy(streak = Streaks.light(it.streak, today)) }
        return true
    }
}

class ResetProgressUseCase(
    private val repo: ProgressRepository,
) {
    operator fun invoke() = repo.reset()
}
