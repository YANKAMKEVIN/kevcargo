import type { Mechanic } from './mechanics';

export interface WorldDef {
  readonly id: number;
  readonly name: string;
  readonly hour: string;
  readonly tagline: string;
  readonly mechanic: Mechanic;
  /** Carte présentée à l'arrivée dans le monde. */
  readonly intro: { readonly title: string; readonly lines: readonly string[] };
  readonly palette: Palette;
  readonly names: readonly string[];
}

export interface Palette {
  readonly sky: [string, string];
  readonly sea: string;
  readonly plank: string;
  readonly plankDark: string;
  readonly wall: string;
  readonly wallTop: string;
  readonly accent: string;
  readonly glow: string;
}

export const WORLDS: readonly WorldDef[] = [
  {
    id: 1,
    name: 'Le Quai des Lanternes',
    hour: '18 h 40',
    tagline: 'Le dernier cargo part à l’aube. Chaque caisse sur sa lanterne.',
    mechanic: 'classique',
    intro: {
      title: 'Ranger le quai',
      lines: ['Pousse les caisses sur les lanternes. On ne peut que pousser, jamais tirer.', 'Annule autant que tu veux : la marée pardonne.'],
    },
    palette: { sky: ['#f3a65a', '#6a3d6e'], sea: '#2e4a6b', plank: '#c9925a', plankDark: '#8f5f36', wall: '#4a3a48', wallTop: '#6e5866', accent: '#ffcf6b', glow: '#ffb347' },
    names: ['Premier service', 'Deux de plus', 'L’allée des filets', 'Coin des mouettes', 'Le treuil grinçant', 'Cordages', 'Entre deux grues', 'Le hangar bleu', 'Pile ou face', 'La ruelle aux casiers', 'Contre-marée', 'Le grand chargement'],
  },
  {
    id: 2,
    name: 'La Chambre froide',
    hour: '21 h 15',
    tagline: 'Ici, la glace ne s’arrête que contre un obstacle.',
    mechanic: 'glace',
    intro: {
      title: 'Caisses de glace',
      lines: ['Une caisse de glace glisse jusqu’au premier obstacle : mur, caisse ou vanne fermée.', 'Sers-toi des caisses de bois comme butées.'],
    },
    palette: { sky: ['#9fd3e6', '#2b3f6b'], sea: '#1f3556', plank: '#9fb4c4', plankDark: '#62788c', wall: '#2d3b55', wallTop: '#4a5d7e', accent: '#bff3ff', glow: '#8de0ff' },
    names: ['Premier givre', 'Patinoire', 'Butée', 'Le congélateur', 'Glissade', 'Banquise', 'Rebond', 'Stalactites', 'L’entrepôt gelé', 'Verglas', 'Cristal', 'Grand froid'],
  },
  {
    id: 3,
    name: 'Le Bassin',
    hour: '23 h 30',
    tagline: 'Pas de pont ? Fais-en un avec une caisse.',
    mechanic: 'eau',
    intro: {
      title: 'Combler l’eau',
      lines: ['Tu ne sais pas nager. Pousse une caisse dans l’eau : elle coule et devient un ponton.', 'Attention, une caisse coulée ne revient pas. Garde-en assez pour les lanternes.'],
    },
    palette: { sky: ['#3f7f8c', '#132a3a'], sea: '#16465a', plank: '#a98a6a', plankDark: '#6b5642', wall: '#203841', wallTop: '#36545c', accent: '#7ff0d0', glow: '#5fe0c0' },
    names: ['Le gué', 'Clapotis', 'Pontons', 'La darse', 'Entre deux eaux', 'Marée basse', 'Le chenal', 'Sous la grue', 'L’écluse sèche', 'Le môle', 'Courants', 'Le grand bassin'],
  },
  {
    id: 4,
    name: 'Les Écluses',
    hour: '2 h 05',
    tagline: 'Les vannes n’ouvrent que si toutes les plaques sont pressées.',
    mechanic: 'vanne',
    intro: {
      title: 'Plaques et vannes',
      lines: ['Une vanne s’ouvre tant que chaque plaque porte une caisse… ou toi.', 'Quand tu quittes la plaque, la vanne se referme derrière.'],
    },
    palette: { sky: ['#8a6fc4', '#241a40'], sea: '#2a2350', plank: '#a8879c', plankDark: '#6b5268', wall: '#2c2240', wallTop: '#47395f', accent: '#ffd36b', glow: '#d59bff' },
    names: ['Première vanne', 'Le sas', 'Contrepoids', 'Bascule', 'La chambre d’écluse', 'Double fond', 'Portes busquées', 'Le bief', 'Pression', 'Le barrage', 'Trop-plein', 'La grande écluse'],
  },
  {
    id: 5,
    name: 'Le Phare',
    hour: '4 h 50',
    tagline: 'Tout ce que tu as appris, avant que le soleil se lève.',
    mechanic: 'mixte',
    intro: {
      title: 'Le dernier quai',
      lines: ['Glace, eau et vannes se mélangent maintenant.', 'Le cargo largue les amarres à l’aube : range tout.'],
    },
    palette: { sky: ['#f6c177', '#1b2340'], sea: '#1d2c4c', plank: '#c4a07a', plankDark: '#7d6046', wall: '#262a3e', wallTop: '#434862', accent: '#ffe08a', glow: '#ffd36b' },
    names: ['Le pied du phare', 'Escalier en colimaçon', 'Brume', 'La lentille', 'Signal', 'Les récifs', 'Feu tournant', 'Vigie', 'La lanterne', 'Avant l’aube', 'Larguez les amarres', 'L’aube'],
  },
];

export const WORLD_BY_ID = new Map(WORLDS.map((w) => [w.id, w]));
