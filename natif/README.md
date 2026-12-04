# Kevcargo natif (Kotlin Multiplatform + Compose Multiplatform)

Le jeu web (`src/`) reste la spécification des règles. Cette version native reprend les 60 quais du jeu
web, y ajoute l'embauche (10 quais d'apprentissage) et la mise à niveau « top 10 » : un seul gros bouton
par écran, premier quai gagné en un geste, impasse expliquée dès qu'elle se crée, cargo à charger,
rituel de la lanterne, quai du jour. Une seule base Kotlin pour Android et iOS.

L'appli s'installe à côté de l'appli Capacitor (`dev.kevin.kevcargo.natif`).
APK : release `natif-v<version de package.json>`, fichier `kevcargo-natif.apk`.

## Modules

| Module | Contenu |
|---|---|
| `kit:core` | Hasard reproductible, sauvegarde versionnée (FNV-1a, copie de secours, migrations), pile d'écrans |
| `kit:ui` | Vibrations, sons, stockage, retour Android, glisser du bord iOS, écran allumé |
| `core` | Domaine en Kotlin pur : règles, solveur, impasses, indices, campagne, port, rituels, sauvegarde v3 |
| `composeApp` | Présentation (ViewModels, UiState, Event) et interface Compose (`ui/<écran>`, `ui/board`, `ui/components`, `ui/theme`) |
| `androidApp` | Coquille Android : splash, bord à bord, signature, version lue dans `package.json` |
| `iosApp` | Coquille SwiftUI générée par XcodeGen (`project.yml`) |
| `outils/` | `fixtures.ts` écrit `spec/` depuis le code web ; `sons.ts` rend les sons WebAudio en WAV |
| `ci/` | `emulateur.sh` (release puis parcours instrumenté, captures) et `simulateur.sh` |

## Conformité au jeu web

`npm run natif:fixtures` exécute le code TypeScript du jeu et écrit `natif/spec/*.json` (pas, poussées,
glissades, pontons, vannes, solutions, enveloppe de sauvegarde octet pour octet). Les tests
`core/src/jvmTest` rejouent ces fixtures en Kotlin. `tests/unit/natif-fixtures.test.ts` échoue si `spec/`
n'est plus à jour. Les sons sont rendus par `npm run natif:sons`.

## Direction artistique : la porte du conteneur

La même que le jeu web (`src/ui/conteneur.css`). L'accueil est la porte d'un conteneur : tôle ondulée
orange dessinée sur Canvas (`ui/components/Freight.kt`), code du conteneur, KEV / CARGO au pochoir, bande
de danger, plaque marine du port avec l'heure du monde en cours, puis une ouverture découpée dans la tôle
sur le jeune docker en ciré jaune (cadrage `DockerFraming`, vérifié debout et couché). Les boutons sont des
étiquettes de fret blanc cassé à ombre dure ; la jaune, posée de travers au dessin seulement, charge ou
reprend le prochain quai. Les fenêtres sont des bordereaux (bande de danger en tête), les tuiles de quai
du papier à filet noir (jaune une fois rangé), les compteurs et le message des plaques marine.

Ce que dit la porte vient de la sauvegarde par une fonction pure du domaine, `Manifests.of`
(`core/…/progress/Manifest.kt`, testée), équivalent de `src/ui/manifeste.ts`.

Polices embarquées, sous licence SIL OFL 1.1 (textes dans `composeResources/files/licences`) : Saira
Stencil One (pochoir), IBM Plex Mono 500 et 700 (imprimé), Nunito (phrases).

## Plateau

`presentation/board/BoardScene` (Kotlin pur, testé) tient les positions interpolées, les pontons, les
vannes, les lanternes allumées et les particules. `ui/board` le dessine sur Canvas : sol et murs en
images mises en cache, entités redessinées à chaque image sans recomposition, voile de nuit percé par
les lanternes (`BlendMode.DstOut`), aube à la victoire. Aucune allocation par image.

## Tests

- `:core:jvmTest` : conformité au web, règles, solveur, impasses, sauvegarde. Couverture d'au moins 90 %.
- `:composeApp:desktopTest` :
  - logique des écrans (les 70 quais rangés d'affilée jusqu'à l'aube, pause, reprise, indice, impasse) ;
  - parcours d'interface sur un écran de 360 x 740 dp ;
  - mesures de la grille d'audit : un seul bouton au premier lancement, gros bouton d'au moins
    240 x 64 dp centré entre 72 et 79 % de la hauteur, cibles d'au moins 48 dp, contrastes WCAG,
    couleurs d'état distinctes pour un œil daltonien.
- `androidApp/src/androidTest` : parcours instrumenté sur émulateur, avec captures.
- iOS : tests Kotlin/Native, puis lancement sur simulateur.

## Commandes

```bash
./gradlew ktlintCheck detekt
./gradlew :kit:core:jvmTest :core:jvmTest :core:koverVerify
./gradlew :composeApp:desktopTest
./gradlew :composeApp:run            # version de bureau
./gradlew :androidApp:assembleDebug
```

Signature : secrets `ANDROID_KEYSTORE_BASE64` et `ANDROID_KEYSTORE_PASSWORD` du dépôt (alias `kevin`).
Sans eux, l'APK est signé avec une clé de debug jetable et la CI l'indique.
