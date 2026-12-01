package dev.kevin.kevcargo.presentation.quais

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import dev.kevin.kevcargo.domain.campaign.Levels
import dev.kevin.kevcargo.domain.campaign.Worlds
import dev.kevin.kevcargo.domain.model.Progress
import dev.kevin.kevcargo.domain.progress.ProgressRules
import dev.kevin.kevcargo.domain.usecase.ObserveProgressUseCase
import dev.kevin.kevcargo.presentation.navigation.AppNavigator
import dev.kevin.kevcargo.presentation.navigation.GameStartGuard
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.flow.stateIn

class QuaisViewModel(
    private val world: Int,
    private val observeProgress: ObserveProgressUseCase,
    private val navigator: AppNavigator,
    private val guard: GameStartGuard,
) : ViewModel() {
    val state: StateFlow<QuaisUiState> =
        observeProgress()
            .map(::toUiState)
            .stateIn(viewModelScope, SharingStarted.Eagerly, toUiState(observeProgress().value))

    fun onEvent(event: QuaisEvent) {
        when (event) {
            is QuaisEvent.QuaiClicked -> {
                val def = Levels.byId(event.id) ?: return
                if (ProgressRules.levelUnlocked(observeProgress().value, def)) guard.request(def)
            }
            QuaisEvent.BackClicked -> navigator.back()
        }
    }

    private fun toUiState(p: Progress): QuaisUiState {
        val w = Worlds.of(world)
        val levels = Levels.ofWorld(w.id)
        val next = levels.firstOrNull { it.id !in p.quais && ProgressRules.levelUnlocked(p, it) }
        return QuaisUiState(
            world = w.id,
            name = w.name,
            hour = w.hour,
            tagline = w.tagline,
            accent = w.palette.accent,
            tiles =
                levels.map {
                    QuaiTileUiState(
                        id = it.id,
                        number = it.number,
                        name = it.name,
                        stars = p.quais[it.id]?.stars ?: 0,
                        isDone = it.id in p.quais,
                        isUnlocked = ProgressRules.levelUnlocked(p, it),
                        isNext = it.id == next?.id,
                        isInProgress = p.current?.levelId == it.id,
                    )
                },
            done = ProgressRules.completedIn(p, w.id),
        )
    }
}
