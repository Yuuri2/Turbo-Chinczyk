import type { PlayerColor } from "./message";

/** Board geometry on a 15×15 grid (cell = 1 unit). Mirrors backend `Board`. */
export const TRACK_SIZE = 52;
export const HOME_START = 52;
export const PAWNS_PER_PLAYER = 4;

export type Cell = [x: number, y: number];

function segment(from: Cell, to: Cell): Cell[] {
    const cells: Cell[] = [];
    const dx = Math.sign(to[0] - from[0]);
    const dy = Math.sign(to[1] - from[1]);
    let [x, y] = from;
    cells.push([x, y]);
    while (x !== to[0] || y !== to[1]) {
        x += dx;
        y += dy;
        cells.push([x, y]);
    }
    return cells;
}

/**
 * Track index 0..51, clockwise, index 0 = Blue start. Each start sits on the arm's
 * corner next to the yard, so the last cell of a lap is the arm's middle end cell
 * and the pawn enters its home stretch in a straight line.
 */
export const TRACK: Cell[] = [
    [0, 6],
    ...segment([1, 6], [5, 6]),
    ...segment([6, 5], [6, 0]),
    [7, 0],
    ...segment([8, 0], [8, 5]),
    ...segment([9, 6], [14, 6]),
    [14, 7],
    ...segment([14, 8], [9, 8]),
    ...segment([8, 9], [8, 14]),
    [7, 14],
    ...segment([6, 14], [6, 9]),
    ...segment([5, 8], [0, 8]),
    [0, 7]
];

export const START_INDEX: Record<PlayerColor, number> = {
    Blue: 0,
    Yellow: 13,
    Green: 26,
    Red: 39
};

/** Home stretch cells (progress 52..55) per colour, leading towards the centre. */
export const HOME: Record<PlayerColor, Cell[]> = {
    Blue: segment([1, 7], [4, 7]),
    Yellow: segment([7, 1], [7, 4]),
    Green: segment([13, 7], [10, 7]),
    Red: segment([7, 13], [7, 10])
};

/** Corner yards (6×6) where pawns wait before being deployed. */
export const YARD_ORIGIN: Record<PlayerColor, Cell> = {
    Blue: [0, 0],
    Yellow: [9, 0],
    Green: [9, 9],
    Red: [0, 9]
};

export function yardSlot(color: PlayerColor, pawnIndex: number): Cell {
    const [ox, oy] = YARD_ORIGIN[color];
    return [ox + 1.5 + (pawnIndex % 2) * 2, oy + 1.5 + Math.floor(pawnIndex / 2) * 2];
}

/** Bonus squares jump to the next bonus square; return squares send back to a start. */
export const JUMP_SQUARES = new Set([3, 8, 16, 21, 29, 34, 42, 47]);
export const RETURN_SQUARES = new Set([5, 18, 31, 44]);

/** Top-left corner of the cell (x, y) where a pawn with the given progress stands. */
export function pawnCell(color: PlayerColor, pawnIndex: number, progress: number): Cell {
    if (progress < 0) {
        return yardSlot(color, pawnIndex);
    }
    if (progress >= HOME_START) {
        return HOME[color][progress - HOME_START];
    }
    return TRACK[(START_INDEX[color] + progress) % TRACK_SIZE];
}

export const COLOR_HEX: Record<PlayerColor, string> = {
    Blue: "#2f6fde",
    Yellow: "#e8b414",
    Green: "#2e9e4f",
    Red: "#d83a3a"
};

export const COLOR_NAME_PL: Record<PlayerColor, string> = {
    Blue: "Niebieski",
    Yellow: "Żółty",
    Green: "Zielony",
    Red: "Czerwony"
};
