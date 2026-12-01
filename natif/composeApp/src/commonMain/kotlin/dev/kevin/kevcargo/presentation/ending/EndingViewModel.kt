package dev.kevin.kevcargo.presentation.ending

import androidx.lifecycle.ViewModel
import dev.kevin.kevcargo.domain.progress.ProgressRules
import dev.kevin.kevcargo.domain.usecase.MarkEndingSeenUseCase
import dev.kevin.kevcargo.domain.usecase.ObserveProgressUseCase
import dev.kevin.kevcargo.presentation.navigation.AppNavigator
import dev.kevin.kevcargo.presentation.navigation.Route
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow

data class EndingUiState(
    val stars: Int = 0,
    val maxStars: Int = 0,
    val quais: Int = 0,
    val moves: Long = 0,
)

sealed interface EndingEvent {
    data object PortClicked : EndingEvent

    data object HomeClicked : EndingEvent
}

/** L'aube : tous les quais sont rangés, le dernier cargo est parti. */
class EndingViewModel(
    observeProgress: ObserveProgressUseCase,
    markEndingSeen: MarkEndingSeenUseCase,
    private val navigator: AppNavigator,
) : ViewModel() {
    val state: StateFlow<EndingUiState>

    init {
        val p = observeProgress().value
        state = MutableStateFlow(EndingUiState(ProgressRules.totalStars(p), ProgressRules.MAX_STARS, p.quais.size, p.stats.moves))
        markEndingSeen()
    }

    fun onEvent(event: EndingEvent) {
        when (event) {
            EndingEvent.PortClicked -> navigator.home(Route.Port)
            EndingEvent.HomeClicked -> navigator.home()
        }
    }
}
