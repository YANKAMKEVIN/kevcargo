package dev.kevin.kevcargo.presentation.port

import dev.kevin.kevcargo.presentation.title.PortSummary

/** Un monde de la nuit sur l'écran du port. */
data class WorldCardUiState(
    val id: Int,
    val name: String,
    val hour: String,
    val tagline: String,
    val done: Int,
    val total: Int,
    val stars: Int,
    val maxStars: Int,
    val isUnlocked: Boolean,
    /** Quais du monde précédent qu'il reste à ranger pour ouvrir celui-ci (0 s'il est ouvert). */
    val toUnlock: Int,
    /** Le monde précédent, à nommer quand il est lui-même encore fermé (sinon `null`). */
    val afterWorld: String? = null,
    val accent: Long,
)

/** Un tampon de destination : obtenu quand le cargo est parti. */
data class StampUiState(
    val rank: Int,
    val cargo: String,
    val destination: String,
    val isEarned: Boolean,
)

data class PortUiState(
    val port: PortSummary = PortSummary(),
    val stamps: List<StampUiState> = emptyList(),
    val worlds: List<WorldCardUiState> = emptyList(),
    val stars: Int = 0,
    val maxStars: Int = 0,
)

sealed interface PortEvent {
    data class WorldClicked(
        val world: Int,
    ) : PortEvent

    data object BackClicked : PortEvent
}
