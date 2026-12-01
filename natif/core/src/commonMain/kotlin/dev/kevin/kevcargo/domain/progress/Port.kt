package dev.kevin.kevcargo.domain.progress

import dev.kevin.kevcargo.domain.campaign.Levels
import dev.kevin.kevcargo.domain.model.Progress

/** Un cargo du port : il part quand son pont porte [Port.CARGO_SIZE] conteneurs. */
data class Cargo(
    /** Rang de départ, à partir de 1. */
    val rank: Int,
    val name: String,
    val destination: String,
)

/** État du chargement : chaque quai rangé pour la première fois charge un conteneur. */
data class PortState(
    /** Conteneurs chargés en tout (quais rangés). */
    val loaded: Int,
    /** Cargos déjà partis. */
    val departed: Int,
    /** Conteneurs sur le pont du cargo à quai. */
    val onDeck: Int,
    /** Quais à ranger avant le prochain départ (0 quand tous les cargos sont partis). */
    val toNext: Int,
    /** Le cargo à quai, ou null quand le dernier est parti. */
    val docked: Cargo?,
)

/** La méta du port : un conteneur par quai, un cargo qui part tous les dix quais, un tampon par destination. */
object Port {
    const val CARGO_SIZE = 10

    val CARGOS: List<Cargo> =
        listOf(
            Cargo(1, "La Mouette", "Douala"),
            Cargo(2, "L’Étoile du Wouri", "Dakar"),
            Cargo(3, "Le Brise-Lames", "Abidjan"),
            Cargo(4, "La Belle Marée", "Lisbonne"),
            Cargo(5, "Le Cap-Vert", "Marseille"),
            Cargo(6, "L’Aurore", "Le Havre"),
            Cargo(7, "Le Brumelune", "Le grand large"),
        ).take(Levels.ALL.size / CARGO_SIZE)

    fun state(p: Progress): PortState = stateFor(p.quais.size)

    fun stateFor(loaded: Int): PortState {
        val departed = (loaded / CARGO_SIZE).coerceAtMost(CARGOS.size)
        val docked = CARGOS.getOrNull(departed)
        val onDeck = if (docked == null) 0 else loaded - departed * CARGO_SIZE
        return PortState(loaded, departed, onDeck, if (docked == null) 0 else CARGO_SIZE - onDeck, docked)
    }

    /** Cargos partis que le joueur n'a pas encore vus partir. */
    fun unseenDepartures(p: Progress): List<Cargo> = CARGOS.subList(p.cargosSeen.coerceIn(0, state(p).departed), state(p).departed)
}
