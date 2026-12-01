package dev.kevin.kevcargo.presentation.settings

data class SettingsUiState(
    val music: Float = 0.5f,
    val sfx: Float = 0.8f,
    val haptics: Boolean = true,
    val reducedMotion: Boolean = false,
    val dpad: Boolean = false,
    /** Premier appui sur « Effacer » : le bouton demande confirmation. */
    val isResetArmed: Boolean = false,
    val version: String = "",
)

sealed interface SettingsEvent {
    data class MusicChanged(
        val value: Float,
    ) : SettingsEvent

    data class SfxChanged(
        val value: Float,
    ) : SettingsEvent

    data object HapticsToggled : SettingsEvent

    data object ReducedMotionToggled : SettingsEvent

    data object DpadToggled : SettingsEvent

    data object ResetClicked : SettingsEvent

    data object BackClicked : SettingsEvent
}
