package dev.kevin.kevcargo.presentation.game

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import dev.kevin.kevcargo.domain.campaign.LevelDef
import dev.kevin.kevcargo.domain.campaign.Levels
import dev.kevin.kevcargo.domain.campaign.Mechanic
import dev.kevin.kevcargo.domain.campaign.Worlds
import dev.kevin.kevcargo.domain.game.Session
import dev.kevin.kevcargo.domain.model.CrateKind
import dev.kevin.kevcargo.domain.model.Dir
import dev.kevin.kevcargo.domain.model.MoveResult
import dev.kevin.kevcargo.domain.model.Stats
import dev.kevin.kevcargo.domain.progress.ProgressRules
import dev.kevin.kevcargo.domain.rules.Rules
import dev.kevin.kevcargo.domain.solver.HintResult
import dev.kevin.kevcargo.domain.usecase.GetHintUseCase
import dev.kevin.kevcargo.domain.usecase.MarkCargosSeenUseCase
import dev.kevin.kevcargo.domain.usecase.MarkIntroSeenUseCase
import dev.kevin.kevcargo.domain.usecase.ObserveProgressUseCase
import dev.kevin.kevcargo.domain.usecase.OpenLevelUseCase
import dev.kevin.kevcargo.domain.usecase.RecordWinUseCase
import dev.kevin.kevcargo.domain.usecase.SaveSessionUseCase
import dev.kevin.kevcargo.presentation.AppConfig
import dev.kevin.kevcargo.presentation.board.BoardSnapshot
import dev.kevin.kevcargo.presentation.feedback.GameFeedback
import dev.kevin.kevcargo.presentation.navigation.AppNavigator
import dev.kevin.kevcargo.presentation.navigation.Route
import kotlinx.coroutines.Job
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch

/** Les cas d'usage d'une partie. */
class GameUseCases(
    val observeProgress: ObserveProgressUseCase,
    val openLevel: OpenLevelUseCase,
    val saveSession: SaveSessionUseCase,
    val recordWin: RecordWinUseCase,
    val getHint: GetHintUseCase,
    val markIntroSeen: MarkIntroSeenUseCase,
    val markCargosSeen: MarkCargosSeenUseCase,
)

/** Ce dont une partie a besoin, regroupé. */
class GameDeps(
    val cases: GameUseCases,
    val feedback: GameFeedback,
    val navigator: AppNavigator,
    val config: AppConfig,
)

/**
 * Une partie sur un quai : gestes (glisser, toucher une case), annulation illimitée, indice, impasse
 * signalée dès qu'elle se crée, victoire. Chaque pas répond tout de suite (son, vibration, plateau).
 */
class GameViewModel(
    levelId: String,
    private val deps: GameDeps,
) : ViewModel() {
    private val cases = deps.cases
    private val def: LevelDef = Levels.byId(levelId) ?: Levels.FIRST
    private val session: Session = cases.openLevel(def)
    private var seq = 0L
    private var fxSeq = 0L
    private var unsaved = Stats()
    private var walk: Job? = null
    private var hintJob: Job? = null

    private val mutable = MutableStateFlow(initialState())
    val state: StateFlow<GameUiState> = mutable.asStateFlow()

    private fun initialState(): GameUiState {
        val p = cases.observeProgress().value
        val world = Worlds.of(def.world)
        val intro =
            if (world.mechanic != Mechanic.APPRENTISSAGE && world.id !in p.introsSeen && def.id !in p.quais) {
                IntroUiState(world.id, world.introTitle, world.hour, world.introLines)
            } else {
                null
            }
        return GameUiState(
            def = def,
            world = world,
            board = BoardSnapshot(session.state, seq),
            best = p.quais[def.id]?.bestMoves,
            goals = def.level.goals.size,
            intro = intro,
            tip = if (world.mechanic == Mechanic.APPRENTISSAGE && def.index <= TIPS) def.index else 0,
            showDpad = p.settings.dpad,
            reducedMotion = p.settings.reducedMotion,
            fast = deps.config.fast,
        ).withSession()
    }

    fun onEvent(event: GameEvent) {
        when (event) {
            is GameEvent.Swiped -> if (isPlayable()) play(listOf(event.dir))
            is GameEvent.CellTapped -> if (isPlayable()) onCellTapped(event.cell)
            GameEvent.UndoClicked -> undo()
            GameEvent.RestartClicked -> restart()
            GameEvent.HintClicked -> hint()
            is GameEvent.StarShown -> deps.feedback.star(event.index)
            GameEvent.DepartureShown -> deps.feedback.departure()
            else -> onMenuEvent(event)
        }
    }

    /** Pause, sortie de la partie, écran de victoire. */
    private fun onMenuEvent(event: GameEvent) {
        when (event) {
            GameEvent.MenuClicked -> pause(true)
            GameEvent.BackPressed -> onBack()
            GameEvent.ResumeClicked -> pause(false)
            GameEvent.QuaisClicked -> leave { deps.navigator.home(Route.Port, Route.Quais(def.world)) }
            GameEvent.QuitClicked, GameEvent.HomeClicked -> leave { deps.navigator.home() }
            GameEvent.IntroDismissed -> dismissIntro()
            GameEvent.NextClicked -> next()
            GameEvent.ReplayClicked -> deps.navigator.replace(Route.Game(def.id))
            else -> Unit
        }
    }

    private fun isPlayable(): Boolean {
        val s = mutable.value
        return s.win == null && s.intro == null && !s.isPaused && !session.solved
    }

    /** Toucher la case voisine pousse ou avance d'un pas ; toucher plus loin y marche par le plus court chemin. */
    private fun onCellTapped(cell: Int) {
        if (cell < 0 || cell == session.state.player) return
        val level = def.level
        val beside = Dir.entries.firstOrNull { level.neighbor(session.state.player, it) == cell }
        when {
            beside != null -> play(listOf(beside))
            else -> session.pathTo(cell)?.let(::play) ?: refuse()
        }
    }

    /** Joue une suite de pas, un par battement (tout de suite en mode rapide). Un nouveau geste remplace la marche. */
    private fun play(path: List<Dir>) {
        walk?.cancel()
        if (path.size == 1 || deps.config.fast) {
            for (d in path) if (!step(d)) break
            return
        }
        walk =
            viewModelScope.launch {
                for (d in path) {
                    if (!step(d)) break
                    delay(STEP_MS)
                }
            }
    }

    /** Un pas : vrai s'il a été joué. */
    private fun step(dir: Dir): Boolean {
        val gatesBefore = Rules.gatesOpen(def.level, session.state)
        val coveredBefore = session.covered
        val hadDeadlock = session.deadlock != null
        val r = session.move(dir) ?: return refuse()
        hintJob?.cancel()
        react(r, gatesBefore, coveredBefore)
        seq++
        mutable.update {
            it
                .copy(
                    board = it.board.copy(state = r.state, seq = seq, move = r),
                    hint = null,
                    isHintBusy = false,
                ).withSession()
        }
        if (session.deadlock != null && !hadDeadlock) deps.feedback.deadlock()
        unsaved += Stats(moves = 1, pushes = if (r.push != null) 1 else 0, sunk = if (r.push?.sank == true) 1 else 0)
        if (session.solved) {
            win()
        } else if (r.push != null) {
            save()
        }
        return true
    }

    private fun react(
        r: MoveResult,
        gatesBefore: Boolean,
        coveredBefore: Int,
    ) {
        val push = r.push
        when {
            push == null -> deps.feedback.step()
            push.sank -> deps.feedback.splash()
            push.kind == CrateKind.GLACE -> deps.feedback.slide()
            else -> deps.feedback.push()
        }
        if (session.covered > coveredBefore) deps.feedback.lantern(session.covered)
        if (Rules.gatesOpen(def.level, r.state) != gatesBefore) deps.feedback.gate()
    }

    private fun refuse(): Boolean {
        deps.feedback.blocked()
        mutable.update { it.copy(board = it.board.copy(bumpSeq = it.board.bumpSeq + 1)) }
        return false
    }

    private fun undo() {
        walk?.cancel()
        hintJob?.cancel()
        if (mutable.value.win != null || !session.undo()) return
        deps.feedback.undo()
        unsaved += Stats(undos = 1)
        snap()
        save()
    }

    private fun restart() {
        walk?.cancel()
        hintJob?.cancel()
        if (mutable.value.win != null) return
        if (session.restart()) {
            deps.feedback.undo()
            snap()
            save()
        }
        mutable.update { it.copy(isPaused = false) }
    }

    /** Remet le plateau sur l'état de la session, sans animation. */
    private fun snap() {
        seq += 2
        mutable.update {
            it.copy(board = it.board.copy(state = session.state, seq = seq, move = null), hint = null, isHintBusy = false).withSession()
        }
    }

    private fun hint() {
        val s = mutable.value
        if (!isPlayable() || s.isHintBusy) return
        walk?.cancel()
        if (session.hints == 0) toast(ToastKind.HINT_COST)
        session.useHint()
        mutable.update { it.copy(isHintBusy = true) }
        val asked = session.state
        hintJob =
            viewModelScope.launch {
                val result = cases.getHint(def, asked)
                if (session.state != asked) return@launch
                when (result) {
                    is HintResult.Path ->
                        mutable.update { it.copy(isHintBusy = false, hint = HintUiState(result.dirs.take(HINT_STEPS), ++fxSeq)) }
                    HintResult.Impasse -> {
                        mutable.update { it.copy(isHintBusy = false) }
                        toast(ToastKind.IMPASSE)
                    }
                    HintResult.Unknown -> {
                        mutable.update { it.copy(isHintBusy = false) }
                        toast(ToastKind.NO_HINT)
                    }
                }
            }
    }

    private fun toast(kind: ToastKind) = mutable.update { it.copy(toast = ToastUiState(kind, ++fxSeq)) }

    private fun pause(paused: Boolean) {
        if (mutable.value.win != null) return
        walk?.cancel()
        if (paused) save()
        mutable.update { it.copy(isPaused = paused) }
    }

    private fun onBack() {
        val s = mutable.value
        when {
            s.win != null -> leave { deps.navigator.home() }
            s.intro != null -> dismissIntro()
            else -> pause(!s.isPaused)
        }
    }

    private fun dismissIntro() {
        cases.markIntroSeen(def.world)
        mutable.update { it.copy(intro = null) }
    }

    private fun leave(go: () -> Unit) {
        walk?.cancel()
        hintJob?.cancel()
        if (!session.solved) save()
        go()
    }

    private fun save() {
        cases.saveSession(session, unsaved)
        unsaved = Stats()
    }

    private fun win() {
        walk?.cancel()
        val summary = cases.recordWin(session, unsaved)
        unsaved = Stats()
        if (summary.departure != null) cases.markCargosSeen()
        deps.feedback.victory()
        mutable.update { it.copy(board = it.board.copy(cheering = true), deadlock = null) }
        val ui = winUiState(session, summary)
        if (deps.config.fast) {
            mutable.update { it.copy(win = ui) }
        } else {
            viewModelScope.launch {
                delay(WIN_DELAY_MS)
                mutable.update { it.copy(win = ui) }
            }
        }
    }

    private fun next() {
        val w = mutable.value.win ?: return
        val following = Levels.next(def.id)
        when {
            w.isEnding -> deps.navigator.replace(Route.Ending)
            following == null -> deps.navigator.home(Route.Port)
            !ProgressRules.levelUnlocked(cases.observeProgress().value, following) -> deps.navigator.home(Route.Port)
            else -> deps.navigator.replace(Route.Game(following.id))
        }
    }

    private fun GameUiState.withSession(): GameUiState =
        copy(
            moves = session.moves,
            pushes = session.pushes,
            covered = session.covered,
            canUndo = session.canUndo,
            deadlock = session.deadlock?.toUiState(),
            coach = if (def.id == Levels.FIRST.id && session.moves == 0) def.optimal.firstOrNull() else null,
        )

    override fun onCleared() {
        if (!session.solved && unsaved != Stats()) save()
    }

    companion object {
        const val STEP_MS = 115L
        const val WIN_DELAY_MS = 1100L
        const val HINT_STEPS = 3
        const val TIPS = 3
    }
}
