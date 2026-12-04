package dev.kevin.kevcargo.presentation.port

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import dev.kevin.kevcargo.domain.campaign.Levels
import dev.kevin.kevcargo.domain.campaign.Worlds
import dev.kevin.kevcargo.domain.model.Progress
import dev.kevin.kevcargo.domain.progress.Port
import dev.kevin.kevcargo.domain.progress.ProgressRules
import dev.kevin.kevcargo.domain.usecase.ObserveProgressUseCase
import dev.kevin.kevcargo.presentation.navigation.AppNavigator
import dev.kevin.kevcargo.presentation.navigation.Route
import dev.kevin.kevcargo.presentation.title.TitleViewModel
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.flow.stateIn

class PortViewModel(
    private val observeProgress: ObserveProgressUseCase,
    private val navigator: AppNavigator,
) : ViewModel() {
    val state: StateFlow<PortUiState> =
        observeProgress()
            .map(::toUiState)
            .stateIn(viewModelScope, SharingStarted.Eagerly, toUiState(observeProgress().value))

    fun onEvent(event: PortEvent) {
        when (event) {
            is PortEvent.WorldClicked ->
                if (ProgressRules.worldUnlocked(observeProgress().value, event.world)) navigator.open(Route.Quais(event.world))
            PortEvent.BackClicked -> navigator.back()
        }
    }

    private fun toUiState(p: Progress): PortUiState {
        val port = Port.state(p)
        return PortUiState(
            port = TitleViewModel.portSummary(port),
            stamps = Port.CARGOS.map { StampUiState(it.rank, it.name, it.destination, it.rank <= port.departed) },
            worlds = Worlds.ALL.indices.map { worldCard(p, it) },
            stars = ProgressRules.totalStars(p),
            maxStars = ProgressRules.MAX_STARS,
        )
    }

    private fun worldCard(
        p: Progress,
        index: Int,
    ): WorldCardUiState {
        val w = Worlds.ALL[index]
        val total = Levels.ofWorld(w.id).size
        val unlocked = ProgressRules.worldUnlocked(p, w.id)
        val previous = Worlds.ALL.getOrNull(index - 1)
        val previousLocked = previous != null && !ProgressRules.worldUnlocked(p, previous.id)
        val needed =
            if (unlocked || previous == null) {
                0
            } else {
                val goal = minOf(ProgressRules.WORLD_UNLOCK, Levels.ofWorld(previous.id).size)
                (goal - ProgressRules.completedIn(p, previous.id)).coerceAtLeast(1)
            }
        return WorldCardUiState(
            id = w.id,
            name = w.name,
            hour = w.hour,
            tagline = w.tagline,
            done = ProgressRules.completedIn(p, w.id),
            total = total,
            stars = ProgressRules.starsIn(p, w.id),
            maxStars = total * ProgressRules.MAX_STARS_PER_LEVEL,
            isUnlocked = unlocked,
            toUnlock = needed,
            afterWorld = if (!unlocked && previousLocked) previous?.name else null,
            accent = w.palette.accent,
        )
    }
}
