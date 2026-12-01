package dev.kevin.kevcargo.presentation.settings

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import dev.kevin.kevcargo.domain.model.GameSettings
import dev.kevin.kevcargo.domain.usecase.ObserveProgressUseCase
import dev.kevin.kevcargo.domain.usecase.ResetProgressUseCase
import dev.kevin.kevcargo.domain.usecase.UpdateSettingsUseCase
import dev.kevin.kevcargo.presentation.AppConfig
import dev.kevin.kevcargo.presentation.navigation.AppNavigator
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.flow.update

class SettingsViewModel(
    observeProgress: ObserveProgressUseCase,
    private val updateSettings: UpdateSettingsUseCase,
    private val resetProgress: ResetProgressUseCase,
    private val navigator: AppNavigator,
    private val config: AppConfig,
) : ViewModel() {
    private val armed = MutableStateFlow(false)

    val state: StateFlow<SettingsUiState> =
        combine(observeProgress(), armed) { p, a -> toUiState(p.settings, a) }
            .stateIn(viewModelScope, SharingStarted.Eagerly, toUiState(observeProgress().value.settings, false))

    fun onEvent(event: SettingsEvent) {
        when (event) {
            is SettingsEvent.MusicChanged -> updateSettings { it.copy(music = event.value.toDouble().coerceIn(0.0, 1.0)) }
            is SettingsEvent.SfxChanged -> updateSettings { it.copy(sfx = event.value.toDouble().coerceIn(0.0, 1.0)) }
            SettingsEvent.HapticsToggled -> updateSettings { it.copy(haptics = !it.haptics) }
            SettingsEvent.ReducedMotionToggled -> updateSettings { it.copy(reducedMotion = !it.reducedMotion) }
            SettingsEvent.DpadToggled -> updateSettings { it.copy(dpad = !it.dpad) }
            SettingsEvent.ResetClicked ->
                if (armed.value) {
                    resetProgress()
                    navigator.home()
                } else {
                    armed.update { true }
                }
            SettingsEvent.BackClicked -> navigator.back()
        }
    }

    private fun toUiState(
        s: GameSettings,
        armed: Boolean,
    ) = SettingsUiState(s.music.toFloat(), s.sfx.toFloat(), s.haptics, s.reducedMotion, s.dpad, armed, config.version)
}
