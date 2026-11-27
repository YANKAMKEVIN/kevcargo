/**
 * Format texte d'un quai (inspiré des grilles classiques, étendu) :
 *   #  mur            (espace) ou -  sol
 *   .  marque (cible) @  docker       +  docker sur marque
 *   $  caisse de bois *  caisse sur marque
 *   i  caisse de glace I  glace sur marque
 *   ~  eau (une caisse qui y tombe coule et devient un ponton)
 *   _  plaque de pression   |  vanne (ouverte tant que toutes les plaques sont pressées)
 *   ,  vide extérieur (décor, infranchissable)
 */
export type CrateKind = 'bois' | 'glace';

export interface Level {
  readonly w: number;
  readonly h: number;
  /** Murs et vide extérieur (infranchissables). */
  readonly wall: readonly boolean[];
  /** Cases hors du quai (dessinées comme de la mer lointaine). */
  readonly outside: readonly boolean[];
  readonly goal: readonly boolean[];
  /** Index de case d'eau → bit dans le masque des pontons. -1 sinon. */
  readonly waterBit: readonly number[];
  readonly waterCells: readonly number[];
  readonly plate: readonly boolean[];
  readonly plates: readonly number[];
  readonly gate: readonly boolean[];
  readonly goals: readonly number[];
  readonly start: LevelStart;
}

export interface LevelStart {
  readonly player: number;
  readonly crates: readonly { pos: number; kind: CrateKind }[];
}

export class LevelFormatError extends Error {}

export function parseLevel(rows: readonly string[]): Level {
  const h = rows.length;
  const w = Math.max(0, ...rows.map((r) => r.length));
  if (h < 3 || w < 3) throw new LevelFormatError('Quai trop petit');
  const n = w * h;
  const wall = new Array<boolean>(n).fill(false);
  const outside = new Array<boolean>(n).fill(false);
  const goal = new Array<boolean>(n).fill(false);
  const plate = new Array<boolean>(n).fill(false);
  const gate = new Array<boolean>(n).fill(false);
  const waterBit = new Array<number>(n).fill(-1);
  const waterCells: number[] = [];
  const crates: { pos: number; kind: CrateKind }[] = [];
  let player = -1;
  for (let y = 0; y < h; y++) {
    for (let x = 0; x < w; x++) {
      const c = rows[y]?.[x] ?? ',';
      const i = y * w + x;
      switch (c) {
        case '#': wall[i] = true; break;
        case ',': wall[i] = true; outside[i] = true; break;
        case ' ': case '-': break;
        case '.': goal[i] = true; break;
        case '@': player = setPlayer(player, i); break;
        case '+': player = setPlayer(player, i); goal[i] = true; break;
        case '$': crates.push({ pos: i, kind: 'bois' }); break;
        case '*': crates.push({ pos: i, kind: 'bois' }); goal[i] = true; break;
        case 'i': crates.push({ pos: i, kind: 'glace' }); break;
        case 'I': crates.push({ pos: i, kind: 'glace' }); goal[i] = true; break;
        case '~': waterBit[i] = waterCells.length; waterCells.push(i); break;
        case '_': plate[i] = true; break;
        case '|': gate[i] = true; break;
        default: throw new LevelFormatError(`Caractère inconnu « ${c} » en ${x},${y}`);
      }
    }
  }
  if (player < 0) throw new LevelFormatError('Pas de docker (@)');
  if (waterCells.length > 30) throw new LevelFormatError('Trop de cases d’eau (30 max)');
  const goals = goal.flatMap((g, i) => (g ? [i] : []));
  if (goals.length === 0) throw new LevelFormatError('Aucune marque');
  if (crates.length < goals.length) throw new LevelFormatError('Moins de caisses que de marques');
  const plates = plate.flatMap((p, i) => (p ? [i] : []));
  if (gate.some(Boolean) && plates.length === 0) throw new LevelFormatError('Vanne sans plaque');
  return { w, h, wall, outside, goal, waterBit, waterCells, plate, plates, gate, goals, start: { player, crates } };
}

function setPlayer(prev: number, i: number): number {
  if (prev >= 0) throw new LevelFormatError('Deux dockers');
  return i;
}

/** Ré-écrit un quai et un état sous forme texte (outil, tests, éditeur). */
export function serialize(level: Level, player: number, crates: readonly { pos: number; kind: CrateKind }[], filled: number): string[] {
  const rows: string[] = [];
  const at = new Map(crates.map((c) => [c.pos, c.kind]));
  for (let y = 0; y < level.h; y++) {
    let row = '';
    for (let x = 0; x < level.w; x++) {
      const i = y * level.w + x;
      const g = level.goal[i];
      const k = at.get(i);
      const wb = level.waterBit[i] ?? -1;
      if (level.outside[i]) row += ',';
      else if (level.wall[i]) row += '#';
      else if (i === player) row += g ? '+' : '@';
      else if (k === 'bois') row += g ? '*' : '$';
      else if (k === 'glace') row += g ? 'I' : 'i';
      else if (wb >= 0) row += filled & (1 << wb) ? '-' : '~';
      else if (level.plate[i]) row += '_';
      else if (level.gate[i]) row += '|';
      else row += g ? '.' : ' ';
    }
    rows.push(row.replace(/,+$/, ''));
  }
  return rows;
}
