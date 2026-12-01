package dev.kevin.kevcargo.presentation.quais

/** Un quai dans la grille de son monde. */
data class QuaiTileUiState(
    val id: String,
    /** Rang dans toute la nuit (« Quai 14 »). */
    val number: Int,
    val name: String,
    val stars: Int,
    val isDone: Boolean,
    val isUnlocked: Boolean,
    /** Le prochain quai conseillé : mis en avant. */
    val isNext: Boolean,
    /** Une partie est entamée sur ce quai. */
    val isInProgress: Boolean,
)

data class QuaisUiState(
    val world: Int = 0,
    val name: String = "",
    val hour: String = "",
    val tagline: String = "",
    val accent: Long = 0xFFFFC63A,
    val tiles: List<QuaiTileUiState> = emptyList(),
    val done: Int = 0,
)

sealed interface QuaisEvent {
    data class QuaiClicked(
        val id: String,
    ) : QuaisEvent

    data object BackClicked : QuaisEvent
}
