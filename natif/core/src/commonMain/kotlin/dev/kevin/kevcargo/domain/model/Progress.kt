package dev.kevin.kevcargo.domain.model

import dev.kevin.kevcargo.domain.game.SavedSession

/** Record d'un quai terminé. */
data class QuaiRecord(
    /** Moins de pas pour le réussir. */
    val bestMoves: Int,
    /** Moins de poussées. */
    val bestPushes: Int,
    /** Étoiles obtenues (1 à 3). */
    val stars: Int,
    /** Indices utilisés lors de la meilleure partie. */
    val hints: Int,
)

data class GameSettings(
    val music: Double = 0.5,
    val sfx: Double = 0.8,
    val haptics: Boolean = true,
    /** Animation réduite (accessibilité). */
    val reducedMotion: Boolean = false,
    /** Afficher les flèches tactiles en plus du glisser/toucher. */
    val dpad: Boolean = false,
)

data class Stats(
    val moves: Long = 0,
    val pushes: Long = 0,
    val undos: Long = 0,
    val sunk: Long = 0,
) {
    operator fun plus(o: Stats) = Stats(moves + o.moves, pushes + o.pushes, undos + o.undos, sunk + o.sunk)
}

/** Série quotidienne : la lanterne du port, à allumer une fois par jour. */
data class Streak(
    /** Dernier jour (jour local depuis 1970) où la lanterne a été allumée ; -1 si jamais. */
    val day: Long = -1,
    val count: Int = 0,
    val best: Int = 0,
)

/** Quai du jour : dernier jour où il a été rangé, et combien l'ont été en tout. */
data class Daily(
    val day: Long = -1,
    val done: Int = 0,
)

/** Toute la progression du joueur (sauvegarde v3). */
data class Progress(
    val quais: Map<String, QuaiRecord> = emptyMap(),
    val settings: GameSettings = GameSettings(),
    val stats: Stats = Stats(),
    /** Mondes dont la carte d'introduction a déjà été montrée. */
    val introsSeen: List<Int> = emptyList(),
    /** Dernier quai ouvert (reprise). */
    val last: String? = null,
    val endingSeen: Boolean = false,
    val writes: Long = 0,
    val streak: Streak = Streak(),
    val daily: Daily = Daily(),
    /** Nombre de départs de cargo déjà fêtés. */
    val cargosSeen: Int = 0,
    /** La main fantôme du tout premier quai a déjà été suivie. */
    val coachDone: Boolean = false,
    /** Partie en cours, pour la reprendre là où elle en était. */
    val current: SavedSession? = null,
)
