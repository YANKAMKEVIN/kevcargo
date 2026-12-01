package dev.kevin.kevcargo.presentation.navigation

/** Les écrans du jeu. */
sealed interface Route {
    data object Title : Route

    /** Le port : le cargo à quai, les destinations, les mondes de la nuit. */
    data object Port : Route

    /** Les quais d'un monde. */
    data class Quais(
        val world: Int,
    ) : Route

    data class Game(
        val levelId: String,
    ) : Route

    data object Settings : Route

    data object Ending : Route
}

/** Une entrée de la pile : un écran et son identifiant unique (durée de vie de ses ViewModels). */
data class Entry(
    val id: Long,
    val route: Route,
)
