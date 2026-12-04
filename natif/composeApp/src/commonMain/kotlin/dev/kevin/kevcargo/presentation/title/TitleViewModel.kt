package dev.kevin.kevcargo.presentation.title

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import dev.kevin.kevcargo.domain.model.Progress
import dev.kevin.kevcargo.domain.progress.DailyQuai
import dev.kevin.kevcargo.domain.progress.DayClock
import dev.kevin.kevcargo.domain.progress.Manifests
import dev.kevin.kevcargo.domain.progress.Port
import dev.kevin.kevcargo.domain.progress.PortState
import dev.kevin.kevcargo.domain.progress.ProgressRules
import dev.kevin.kevcargo.domain.progress.Streaks
import dev.kevin.kevcargo.domain.usecase.LightLanternUseCase
import dev.kevin.kevcargo.domain.usecase.ObserveProgressUseCase
import dev.kevin.kevcargo.presentation.AppConfig
import dev.kevin.kevcargo.presentation.feedback.GameFeedback
import dev.kevin.kevcargo.presentation.navigation.AppNavigator
import dev.kevin.kevcargo.presentation.navigation.GameStartGuard
import dev.kevin.kevcargo.presentation.navigation.Route
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.stateIn

/** Ce dont l'écran titre a besoin, regroupé. */
class TitleDeps(
    val observeProgress: ObserveProgressUseCase,
    val lightLantern: LightLanternUseCase,
    val clock: DayClock,
    val navigator: AppNavigator,
    val guard: GameStartGuard,
    val feedback: GameFeedback,
    val config: AppConfig,
)

class TitleViewModel(
    private val deps: TitleDeps,
) : ViewModel() {
    private val justLit = MutableStateFlow(false)

    val state: StateFlow<TitleUiState> =
        combine(deps.observeProgress(), justLit) { p, lit -> toUiState(p, lit) }
            .stateIn(viewModelScope, SharingStarted.Eagerly, toUiState(deps.observeProgress().value, false))

    fun onEvent(event: TitleEvent) {
        val p = deps.observeProgress().value
        when (event) {
            TitleEvent.PlayClicked -> deps.guard.request(ProgressRules.nextToPlay(p))
            TitleEvent.PortClicked -> deps.navigator.open(Route.Port)
            TitleEvent.DailyClicked -> deps.guard.request(DailyQuai.of(p, deps.clock.today()))
            TitleEvent.SettingsClicked -> deps.navigator.open(Route.Settings)
            TitleEvent.LanternClicked ->
                if (deps.lightLantern()) {
                    justLit.value = true
                    deps.feedback.ritual()
                }
        }
    }

    private fun toUiState(
        p: Progress,
        lit: Boolean,
    ): TitleUiState {
        val today = deps.clock.today()
        val next = ProgressRules.nextToPlay(p)
        val daily = DailyQuai.of(p, today)
        return TitleUiState(
            quaiNumber = next.number,
            quaiName = next.name,
            isResuming = p.current?.levelId == next.id,
            isFirstLaunch = p.quais.isEmpty(),
            stars = ProgressRules.totalStars(p),
            port = portSummary(Port.state(p)),
            streak = Streaks.current(p.streak, today),
            canLight = p.quais.isNotEmpty() && Streaks.canLight(p.streak, today),
            justLit = lit,
            dailyNumber = daily.number,
            dailyName = daily.name,
            isDailyDone = DailyQuai.doneToday(p, today),
            version = deps.config.version,
            manifest = Manifests.of(p),
            reducedMotion = p.settings.reducedMotion,
        )
    }

    companion object {
        fun portSummary(s: PortState) =
            PortSummary(
                onDeck = s.onDeck,
                size = Port.CARGO_SIZE,
                toNext = s.toNext,
                cargo = s.docked?.name,
                destination = s.docked?.destination,
                departed = s.departed,
            )
    }
}
