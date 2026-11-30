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
