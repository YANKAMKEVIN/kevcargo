package dev.kevin.kevcargo.presentation.game

import dev.kevin.kevcargo.domain.campaign.LevelDef
import dev.kevin.kevcargo.domain.campaign.WorldDef
import dev.kevin.kevcargo.domain.model.Dir
import dev.kevin.kevcargo.presentation.board.BoardSnapshot
import dev.kevin.kevcargo.presentation.title.PortSummary

/** Pourquoi une caisse est perdue : dit en clair au joueur, jamais par la seule couleur. */
enum class DeadlockKind { CORNER, NO_LANTERN }

/** Impasse certaine, signalée dès qu'elle se crée : la caisse fautive et, dans un coin, les deux murs. */
data class DeadlockUiState(
    val kind: DeadlockKind,
    val crateCell: Int,
    val walls: List<Int> = emptyList(),
)

/** Flèches de l'indice : les prochains pas conseillés depuis la position de Kev. */
data class HintUiState(
    val dirs: List<Dir>,
    val seq: Long,
)

enum class ToastKind { IMPASSE, NO_HINT, HINT_COST }

data class ToastUiState(
    val kind: ToastKind,
    val seq: Long,
)

/** Carte d'introduction d'un monde (nouvelle mécanique), montrée une fois. */
data class IntroUiState(
    val world: Int,
    val title: String,
    val hour: String,
    val lines: List<String>,
)

/** Comment la partie s'est passée : nomme la performance sur l'écran de victoire. */
enum class Performance { PERFECT, CLOSE, DONE, HELPED }

data class WinUiState(
    /** Variante du titre de victoire (0 à 7), pour qu'il change d'un quai à l'autre. */
    val titleVariant: Int,
    val stars: Int,
    val moves: Int,
    val optimal: Int,
    val performance: Performance,
    val isRecord: Boolean,
    val isFirst: Boolean,
    /** La prochaine récompense, visible : le chargement du cargo. */
    val port: PortSummary,
    /** Le cargo qui part grâce à ce quai (nom, destination), ou null. */
    val departureCargo: String? = null,
    val departureDestination: String? = null,
    val isDailyDone: Boolean = false,
    val nextNumber: Int? = null,
    val nextName: String? = null,
    /** Tous les quais sont rangés : le bouton mène à l'aube. */
    val isEnding: Boolean = false,
)

data class GameUiState(
    val def: LevelDef,
    val world: WorldDef,
    val board: BoardSnapshot,
    val moves: Int = 0,
    val pushes: Int = 0,
    val covered: Int = 0,
    val goals: Int = 0,
    /** Record de pas sur ce quai, s'il a déjà été rangé. */
    val best: Int? = null,
    val canUndo: Boolean = false,
    val isHintBusy: Boolean = false,
    val hint: HintUiState? = null,
    val deadlock: DeadlockUiState? = null,
    val toast: ToastUiState? = null,
    val intro: IntroUiState? = null,
    /** Main fantôme du tout premier quai : la direction du geste à faire. */
    val coach: Dir? = null,
    /** Astuce courte des premiers quais de l'embauche (1 à 3), ou 0. */
    val tip: Int = 0,
    val isPaused: Boolean = false,
    val win: WinUiState? = null,
    val showDpad: Boolean = false,
    val reducedMotion: Boolean = false,
    val fast: Boolean = false,
)

sealed interface GameEvent {
    data class Swiped(
        val dir: Dir,
    ) : GameEvent

    data class CellTapped(
        val cell: Int,
    ) : GameEvent

    data object UndoClicked : GameEvent

    data object RestartClicked : GameEvent

    data object HintClicked : GameEvent

    data object MenuClicked : GameEvent

    data object BackPressed : GameEvent

    data object ResumeClicked : GameEvent

    data object QuaisClicked : GameEvent

    data object QuitClicked : GameEvent

    data object IntroDismissed : GameEvent

    data object NextClicked : GameEvent

    data object ReplayClicked : GameEvent

    data object HomeClicked : GameEvent

    /** Une étoile vient d'éclore sur l'écran de victoire (son). */
    data class StarShown(
        val index: Int,
    ) : GameEvent

    /** Le départ du cargo vient d'être montré (corne de brume). */
    data object DepartureShown : GameEvent
}
