package dev.kevin.kevcargo.domain.progress

import dev.kevin.kevcargo.domain.campaign.Levels
import dev.kevin.kevcargo.domain.campaign.Worlds
import dev.kevin.kevcargo.domain.model.Progress

/**
 * Ce que la porte du conteneur affiche à l'accueil : rien d'inventé, tout vient de la sauvegarde.
 * L'heure et le nom sont ceux du monde du prochain quai ; l'étiquette principale nomme ce quai.
 */
data class Manifest(
    /** Au moins un quai rangé : l'étiquette principale dit « Reprendre », sinon « Charger ». */
    val started: Boolean,
    /** Heure du monde en cours, telle que le port l'affiche (« 18 h 40 »). */
    val hour: String,
    /** Nom du monde en cours. */
    val world: String,
    /** Le quai que lance l'étiquette principale. */
    val quaiNumber: Int,
    val quaiName: String,
    /** Quais déjà rangés, sur le total de la nuit. */
    val stowed: Int,
    val total: Int,
    /** Étoiles gagnées, sur le maximum. */
    val stars: Int,
    val maxStars: Int,
)

object Manifests {
    fun of(p: Progress): Manifest {
        val next = ProgressRules.nextToPlay(p)
        val world = Worlds.byId(next.world) ?: Worlds.FIRST
        val stowed = p.quais.keys.count { Levels.byId(it) != null }
        return Manifest(
            started = stowed > 0,
            hour = world.hour,
            world = world.name,
            quaiNumber = next.number,
            quaiName = next.name,
            stowed = stowed,
            total = Levels.ALL.size,
            stars = ProgressRules.totalStars(p),
            maxStars = ProgressRules.MAX_STARS,
        )
    }
}
