# Kevcargo

Puzzle de caisses original, jouable dans le navigateur, au doigt comme au clavier.

Une nuit au port de Brumelune : le dernier cargo part à l’aube, et Kev, jeune docker au ciré jaune, doit ranger chaque caisse sur sa lanterne. 60 quais répartis en 5 mondes, de 18 h 40 à l’aube.

**Jouer :** https://yankamkevin.github.io/kevcargo/

## Les mécaniques

| Monde | Heure | Nouveauté |
|---|---|---|
| Le Quai des Lanternes | 18 h 40 | Pousser (jamais tirer) les caisses sur les lanternes |
| La Chambre froide | 21 h 15 | Les caisses de glace glissent jusqu’au premier obstacle |
| Le Bassin | 23 h 30 | Kev ne nage pas : une caisse poussée dans l’eau coule et devient un ponton |
| Les Écluses | 2 h 05 | Une vanne s’ouvre tant que toutes les plaques sont pressées (caisse ou Kev) |
| Le Phare | 4 h 50 | Tout se mélange |

Chaque quai est **prouvé soluble** : un solveur (recherche en largeur, optimale en nombre de pas) l’a résolu, et la CI rejoue toutes les solutions. Trois étoiles si tu égales le solveur.

**La nuit sur le quai :** un voile de nuit couvre le port (de plus en plus sombre jusqu'aux Écluses, puis l'aube approche au Phare). Kev porte sa lanterne, chaque lanterne du quai s'embrase quand une caisse s'y pose (éclat, onde lumineuse, vibration), et le voile se lève comme une aube quand le quai est rangé.

**Les lanternes de fer (version 1.3) :** chaque cible est une vraie lanterne posée au sol, éteinte (verre sombre, braise), entourée de chevrons qui invitent à pousser. Quand une caisse s'y pose, la lanterne monte sur la caisse et s'embrase : la cible se lit par sa forme, pas seulement par sa couleur. Kev marche (les bottes alternent), tend les bras quand il pousse, fait « o » sous l'effort et tient sa lanterne à la main. Sur ordinateur, le plateau est plus grand (cases jusqu'à 104 px).

**Le tampon du port (version 1.4) :** quand le quai est rangé, les lanternes se rallument une à une de gauche à droite, puis le tampon rouge « QUAI RANGÉ » de la capitainerie s'abat sur le plateau (coup sourd, vibration, petite secousse). La carte de victoire n'arrive qu'après, à 2 s : on voit d'abord ce qu'on a accompli.

**Kev salue (version 1.5) :** la carte de fin de quai est devenue un vrai bilan. Kev apparaît en médaillon : il salue de la main quand le quai est parfait, il pousse encore sa caisse sinon. Il annonce un titre qui nomme la performance (8 titres : « Pile au solveur ! », « Nouveau record ! », « Bien rangé ! »…). Puis les éléments arrivent en file, toutes les 300 ms : les étoiles tombent une à une avec un tintement qui monte, les compteurs défilent, une phrase chiffre l'écart avec le solveur, et la suite (« Ensuite : 1-2 · Deux de plus », ou le monde qui s'ouvre) arrive en dernier. Le gros bouton « Quai suivant » est là dès le début. En mouvement réduit, tout arrive d'un coup.

## Commandes

- Flèches, ZQSD ou WASD ; Z / Retour arrière : annuler ; R : recommencer ; H : indice
- Téléphone : glisse pour faire un pas, touche une case pour y marcher, touche une caisse voisine pour la pousser. Flèches à l’écran en option.
- Annulation illimitée. L’indice montre les prochains pas (deux étoiles au plus).

## Appli Android

L'APK se télécharge depuis le téléphone : <https://github.com/yankamkevin/kevcargo/releases/latest/download/kevcargo.apk> (l'ouvrir, puis autoriser l'installation).

- Plein écran, écran toujours allumé, icône et écran de démarrage tirés des illustrations du jeu (le docker qui pousse sa caisse).
- Bouton retour :
  - il referme d'abord la fenêtre ouverte (leçon, quai réussi, réglages) ;
  - dans un quai, il ramène à la liste des quais, puis aux quais du port, puis au titre ;
  - au titre, il quitte l'appli.
- Quand l'appli passe derrière, le son se coupe et la progression est enregistrée.
- Tout est embarqué, polices comprises, sans service worker : l'appli marche hors ligne.

La CI (`.github/workflows/android.yml`) construit l'APK, le fait jouer au doigt sur un émulateur Android (`e2e/android.mjs` : premier quai résolu en glissant le doigt, bouton retour, arrière-plan, paysage) puis le publie dans les Releases à chaque fusion. Signature : secrets `ANDROID_KEYSTORE_BASE64` et `ANDROID_KEYSTORE_PASSWORD`, créés par `bash mobile/creer-cle.sh`.

## Appli iOS

Le même jeu existe en appli iPhone et iPad (Capacitor), construite et lancée sur un simulateur iPhone à chaque PR (`.github/workflows/ios.yml`, `e2e/ios.mjs`).

- **Usages d'iOS** : plein écran sans barre d'état, indicateur d'accueil discret (un premier glisser du bas ne quitte pas la partie par mégarde), interface hors de l'encoche et de la barre d'accueil (`env(safe-area-inset-*)`), pas de rebond de la page. Le **glisser depuis le bord gauche** fait ce que fait le bouton retour d'Android ; l'appli ne se ferme jamais d'elle-même (règle de l'App Store). En arrière-plan, la partie se met en pause.
- **Icône et démarrage** : `npm run mobile:icones-ios` (même source que l'icône Android).
- **Version** : `npm run mobile:ios` reprend la version de `package.json` (et le numéro de build, comme le versionCode d'Android).

```bash
npm run mobile:ios      # jeu construit -> ios/ (Mac avec Xcode pour la suite)
open ios/App/App.xcodeproj
```

**Ce qu'il reste à faire de ton côté (Kevin)** : sans compte Apple Developer (99 $ par an), l'appli n'est pas signée ; elle tourne sur le simulateur mais ne s'installe ni sur un vrai iPhone, ni sur TestFlight, ni sur l'App Store. Avec le compte, il faudra créer l'identifiant `dev.kevin.kevcargo` dans App Store Connect et ajouter aux secrets du dépôt le certificat de distribution et une clé d'API App Store Connect ; la CI pourra alors publier sur TestFlight.

## Technique

- TypeScript strict, Vite, aucun framework ; rendu Canvas 2D avec couches statiques en cache (perf mobile), sons synthétisés en WebAudio.
- `src/sim` : règles pures et immuables · `src/solver` : solveur BFS + indice dans un Web Worker · `tools/` : générateur de quais (génération inverse pour les quais classiques, filtre de « nécessité » : chaque mécanique doit être indispensable).
- Sauvegarde versionnée (v2) avec migrations, somme de contrôle, copie de secours et nettoyage champ par champ.
- Tests : Vitest (règles, solveur, sauvegarde, progression, les 60 quais) et Playwright (parcours mobile + ordinateur, campagne complète des 60 quais jouée dans le vrai jeu). La CI bloque à la moindre erreur.

```
npm ci
npm run dev        # jeu en local
npm run verify     # typage, lint, tests, build
npm run e2e        # parcours Playwright
npm run generate   # régénère les quais (long)
```
