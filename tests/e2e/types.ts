export interface KevDebug {
  level(): string | null;
  solved(): boolean;
  moves(): number;
  queue(dirs: string): void;
  idle(): boolean;
  solution(id: string): string;
  cellCenter(cell: number): { x: number; y: number };
  start(id: string): void;
  lit(): number;
  save(): { quais: Record<string, { stars: number; bestMoves: number }>; settings: { dpad: boolean } };
}
declare global {
  interface Window {
    __kevcargo: KevDebug;
  }
}
