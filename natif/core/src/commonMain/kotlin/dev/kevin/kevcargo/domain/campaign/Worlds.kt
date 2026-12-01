package dev.kevin.kevcargo.domain.campaign

/** Mécanique introduite par un monde. */
enum class Mechanic { APPRENTISSAGE, CLASSIQUE, GLACE, EAU, VANNE, MIXTE }

/** Couleurs d'un monde, en ARGB (le domaine ne dépend pas de l'interface). */
data class Palette(
    val skyTop: Long,
    val skyBottom: Long,
    val sea: Long,
    val plank: Long,
    val plankDark: Long,
    val wall: Long,
    val wallTop: Long,
    val accent: Long,
    val glow: Long,
)

data class WorldDef(
    val id: Int,
    val name: String,
    val hour: String,
    val tagline: String,
    val mechanic: Mechanic,
    val introTitle: String,
    val introLines: List<String>,
    val palette: Palette,
    val names: List<String>,
    /** Profondeur de la nuit sur le plateau (opacité du voile) : crépuscule, nuit noire, puis l'aube qui approche. */
    val nightDepth: Float,
)

object Worlds {
    val ALL: List<WorldDef> =
        listOf(
            WorldDef(
                id = 0,
                name = "L’embauche",
                hour = "17 h 55",
                tagline = "Premier soir au port. Le chef de quai te regarde faire.",
                mechanic = Mechanic.APPRENTISSAGE,
                introTitle = "Bienvenue au port",
                introLines = listOf("Glisse le doigt pour avancer. Pousse chaque caisse sur une lanterne."),
                palette =
                    Palette(0xFFFFD08A, 0xFFB5566A, 0xFF3B5F80, 0xFFD4A06A, 0xFF96683C, 0xFF5A4550, 0xFF7D6470, 0xFFFFE08A, 0xFFFFC35A),
                names =
                    listOf(
                        "Premier geste",
                        "Faire le tour",
                        "Déjà rangée",
                        "L’allée",
                        "Deux lanternes",
                        "Chassé-croisé",
                        "Le carrefour",
                        "Le pilier",
                        "Trois de front",
                        "Fin de l’essai",
                    ),
                nightDepth = 0.38f,
            ),
            WorldDef(
                id = 1,
                name = "Le Quai des Lanternes",
                hour = "18 h 40",
                tagline = "Le dernier cargo part à l’aube. Chaque caisse sur sa lanterne.",
                mechanic = Mechanic.CLASSIQUE,
                introTitle = "Ranger le quai",
                introLines =
                    listOf(
                        "Pousse les caisses sur les lanternes. On ne peut que pousser, jamais tirer.",
                        "Annule autant que tu veux : la marée pardonne.",
                    ),
                palette =
                    Palette(0xFFF3A65A, 0xFF6A3D6E, 0xFF2E4A6B, 0xFFC9925A, 0xFF8F5F36, 0xFF4A3A48, 0xFF6E5866, 0xFFFFCF6B, 0xFFFFB347),
                names =
                    listOf(
                        "Premier service",
                        "Deux de plus",
                        "L’allée des filets",
                        "Coin des mouettes",
                        "Le treuil grinçant",
                        "Cordages",
                        "Entre deux grues",
                        "Le hangar bleu",
                        "Pile ou face",
                        "La ruelle aux casiers",
                        "Contre-marée",
                        "Le grand chargement",
                    ),
                nightDepth = 0.5f,
            ),
            WorldDef(
                id = 2,
                name = "La Chambre froide",
                hour = "21 h 15",
                tagline = "Ici, la glace ne s’arrête que contre un obstacle.",
                mechanic = Mechanic.GLACE,
                introTitle = "Caisses de glace",
                introLines =
                    listOf(
                        "Une caisse de glace glisse jusqu’au premier obstacle : mur, caisse ou vanne fermée.",
                        "Sers-toi des caisses de bois comme butées.",
                    ),
                palette =
                    Palette(0xFF9FD3E6, 0xFF2B3F6B, 0xFF1F3556, 0xFF9FB4C4, 0xFF62788C, 0xFF2D3B55, 0xFF4A5D7E, 0xFFBFF3FF, 0xFF8DE0FF),
                names =
                    listOf(
                        "Premier givre",
                        "Patinoire",
                        "Butée",
                        "Le congélateur",
                        "Glissade",
                        "Banquise",
                        "Rebond",
                        "Stalactites",
                        "L’entrepôt gelé",
                        "Verglas",
                        "Cristal",
                        "Grand froid",
                    ),
                nightDepth = 0.6f,
            ),
            WorldDef(
                id = 3,
                name = "Le Bassin",
                hour = "23 h 30",
                tagline = "Pas de pont ? Fais-en un avec une caisse.",
                mechanic = Mechanic.EAU,
                introTitle = "Combler l’eau",
                introLines =
                    listOf(
                        "Tu ne sais pas nager. Pousse une caisse dans l’eau : elle coule et devient un ponton.",
                        "Attention, une caisse coulée ne revient pas. Garde-en assez pour les lanternes.",
                    ),
                palette =
                    Palette(0xFF3F7F8C, 0xFF132A3A, 0xFF16465A, 0xFFA98A6A, 0xFF6B5642, 0xFF203841, 0xFF36545C, 0xFF7FF0D0, 0xFF5FE0C0),
                names =
                    listOf(
                        "Le gué",
                        "Clapotis",
                        "Pontons",
                        "La darse",
                        "Entre deux eaux",
                        "Marée basse",
                        "Le chenal",
                        "Sous la grue",
                        "L’écluse sèche",
                        "Le môle",
                        "Courants",
                        "Le grand bassin",
                    ),
                nightDepth = 0.68f,
            ),
            WorldDef(
                id = 4,
                name = "Les Écluses",
                hour = "2 h 05",
                tagline = "Les vannes n’ouvrent que si toutes les plaques sont pressées.",
                mechanic = Mechanic.VANNE,
                introTitle = "Plaques et vannes",
                introLines =
                    listOf(
                        "Une vanne s’ouvre tant que chaque plaque porte une caisse… ou toi.",
                        "Quand tu quittes la plaque, la vanne se referme derrière.",
                    ),
                palette =
                    Palette(0xFF8A6FC4, 0xFF241A40, 0xFF2A2350, 0xFFA8879C, 0xFF6B5268, 0xFF2C2240, 0xFF47395F, 0xFFFFD36B, 0xFFD59BFF),
                names =
                    listOf(
                        "Première vanne",
                        "Le sas",
                        "Contrepoids",
                        "Bascule",
                        "La chambre d’écluse",
                        "Double fond",
                        "Portes busquées",
                        "Le bief",
                        "Pression",
                        "Le barrage",
                        "Trop-plein",
                        "La grande écluse",
                    ),
                nightDepth = 0.72f,
            ),
            WorldDef(
                id = 5,
                name = "Le Phare",
                hour = "4 h 50",
                tagline = "Tout ce que tu as appris, avant que le soleil se lève.",
                mechanic = Mechanic.MIXTE,
                introTitle = "Le dernier quai",
                introLines =
                    listOf(
                        "Glace, eau et vannes se mélangent maintenant.",
                        "Le cargo largue les amarres à l’aube : range tout.",
                    ),
                palette =
                    Palette(0xFFF6C177, 0xFF1B2340, 0xFF1D2C4C, 0xFFC4A07A, 0xFF7D6046, 0xFF262A3E, 0xFF434862, 0xFFFFE08A, 0xFFFFD36B),
                names =
                    listOf(
                        "Le pied du phare",
                        "Escalier en colimaçon",
                        "Brume",
                        "La lentille",
                        "Signal",
                        "Les récifs",
                        "Feu tournant",
                        "Vigie",
                        "La lanterne",
                        "Avant l’aube",
                        "Larguez les amarres",
                        "L’aube",
                    ),
                nightDepth = 0.58f,
            ),
        )

    private val byId: Map<Int, WorldDef> = ALL.associateBy { it.id }

    val FIRST: WorldDef = ALL.first()

    fun byId(id: Int): WorldDef? = byId[id]

    fun of(id: Int): WorldDef = byId[id] ?: FIRST
}
