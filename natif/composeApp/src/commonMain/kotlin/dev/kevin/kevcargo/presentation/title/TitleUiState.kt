package dev.kevin.kevcargo.presentation.title

/** Résumé du chargement du cargo à quai (la prochaine récompense, toujours visible). */
data class PortSummary(
    val onDeck: Int = 0,
    val size: Int = 10,
    val toNext: Int = 10,
    val cargo: String? = null,
    val destination: String? = null,
    val departed: Int = 0,
)

data class TitleUiState(
    /** Quai que lance le gros bouton. */
    val quaiNumber: Int = 1,
    val quaiName: String = "",
    /** Une partie est entamée sur ce quai : le bouton la reprend. */
    val isResuming: Boolean = false,
    /** Tout premier lancement : rien d'autre que le gros bouton. */
    val isFirstLaunch: Boolean = true,
    val stars: Int = 0,
    val port: PortSummary = PortSummary(),
    /** Série de nuits où la lanterne du port a été allumée. */
    val streak: Int = 0,
    /** La lanterne du jour attend d'être allumée (rituel). */
    val canLight: Boolean = false,
    /** Elle vient d'être allumée : l'écran le fête. */
    val justLit: Boolean = false,
    val dailyNumber: Int = 1,
    val dailyName: String = "",
    val isDailyDone: Boolean = false,
    val version: String = "",
)

sealed interface TitleEvent {
    data object PlayClicked : TitleEvent

    data object PortClicked : TitleEvent

    data object DailyClicked : TitleEvent

    data object LanternClicked : TitleEvent

    data object SettingsClicked : TitleEvent
}
