package dev.kevin.kevcargo.presentation.feedback

import dev.kevin.kevcargo.domain.model.GameSettings
import dev.kevin.kit.ui.Haptics
import dev.kevin.kit.ui.SoundPlayer

/** Noms des sons de la banque (rendue depuis le synthé du jeu web, voir natif/outils/sons.ts). */
object Sounds {
    const val LANTERN_NOTES = 5
    const val STARS = 3
    const val MUSIC = "musique"
    const val STEP = "pas"
    const val PUSH = "pousse"
    const val SLIDE = "glisse"
    const val SPLASH = "plouf"
    const val GATE = "vanne"
    const val VICTORY = "victoire"
    const val UNDO = "annule"
    const val BLOCKED = "bloque"
    const val UI = "clic"
    const val DEADLOCK = "impasse"
    const val DEPARTURE = "depart"
    const val RITUAL = "rituel"

    fun lantern(i: Int) = "lanterne_${i.mod(LANTERN_NOTES)}"

    fun star(i: Int) = "etoile_${i.coerceIn(0, STARS - 1)}"

    val ALL: List<String> =
        listOf(MUSIC, STEP, PUSH, SLIDE, SPLASH, GATE, VICTORY, UNDO, BLOCKED, UI, DEADLOCK, DEPARTURE, RITUAL) +
            (0 until LANTERN_NOTES).map(::lantern) +
            (0 until STARS).map(::star)
}

/** Sons et vibrations du jeu, selon les réglages du joueur. Chaque geste a sa réponse dès la première image. */
class GameFeedback(
    private val sounds: SoundPlayer,
    private val haptics: Haptics,
    private val settings: () -> GameSettings,
) {
    private val sfx: Float get() = settings().sfx.toFloat()
    private val hapticsOn: Boolean get() = settings().haptics

    fun step() = sounds.play(Sounds.STEP, sfx)

    /** Une caisse de bois poussée d'une case : frottement sourd, clic haptique. */
    fun push() {
        sounds.play(Sounds.PUSH, sfx)
        if (hapticsOn) haptics.click()
    }

    /** Une caisse de glace qui file jusqu'à l'obstacle. */
    fun slide() {
        sounds.play(Sounds.SLIDE, sfx)
        if (hapticsOn) haptics.tick()
    }

    fun splash() {
        sounds.play(Sounds.SPLASH, sfx)
        if (hapticsOn) haptics.thud(SPLASH_THUD)
    }

    fun gate() {
        sounds.play(Sounds.GATE, sfx)
        if (hapticsOn) haptics.click()
    }

    /** Une lanterne s'embrase : la note monte avec le nombre de lanternes allumées. */
    fun lantern(lit: Int) {
        sounds.play(Sounds.lantern(lit - 1), sfx)
        if (hapticsOn) haptics.thud(LANTERN_THUD)
    }

    fun blocked() {
        sounds.play(Sounds.BLOCKED, sfx)
        if (hapticsOn) haptics.tick()
    }

    fun undo() {
        sounds.play(Sounds.UNDO, sfx)
        if (hapticsOn) haptics.tick()
    }

    /** Une caisse vient de se coincer : deux notes qui descendent, vibration d'échec. */
    fun deadlock() {
        sounds.play(Sounds.DEADLOCK, sfx)
        if (hapticsOn) haptics.failure()
    }

    fun ui() {
        sounds.play(Sounds.UI, sfx)
        if (hapticsOn) haptics.tick()
    }

    fun victory() {
        sounds.play(Sounds.VICTORY, sfx)
        if (hapticsOn) haptics.success()
    }

    fun star(i: Int) {
        sounds.play(Sounds.star(i), sfx)
        if (hapticsOn) haptics.click()
    }

    /** La corne de brume du cargo qui part. */
    fun departure() {
        sounds.play(Sounds.DEPARTURE, sfx)
        if (hapticsOn) haptics.success()
    }

    /** La lanterne du port s'allume (rituel du jour). */
    fun ritual() {
        sounds.play(Sounds.RITUAL, sfx)
        if (hapticsOn) haptics.success()
    }

    /** Musique d'ambiance (coupée si le volume est nul). */
    fun music() {
        val v = settings().music.toFloat()
        if (v <= 0f) sounds.stopLoop() else sounds.loop(Sounds.MUSIC, v)
    }

    fun suspend(background: Boolean) = sounds.suspendAll(background)

    private companion object {
        const val SPLASH_THUD = 0.7f
        const val LANTERN_THUD = 0.45f
    }
}
