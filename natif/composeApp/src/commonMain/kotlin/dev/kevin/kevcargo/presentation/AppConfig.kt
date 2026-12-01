package dev.kevin.kevcargo.presentation

/** Réglages de lancement. Les parcours automatisés lancent le jeu en mode rapide. */
data class AppConfig(
    /** Animations instantanées et aucune attente artificielle. */
    val fast: Boolean = false,
    val version: String = "",
)
