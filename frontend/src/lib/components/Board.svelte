<script lang="ts">
    import { untrack } from "svelte";
    import type { GameSnapshot, PlayerColor } from "$lib/game/message";
    import {
        COLOR_HEX,
        COLOR_NAME_PL,
        HOME,
        HOME_START,
        JUMP_SQUARES,
        PAWNS_PER_PLAYER,
        RETURN_SQUARES,
        START_INDEX,
        TRACK,
        YARD_ORIGIN,
        pawnCell,
        yardSlot,
        type Cell
    } from "$lib/game/boardLayout";

    let {
        game,
        myColor = null,
        canPlay = false,
        onPlay
    }: {
        game: GameSnapshot;
        myColor?: PlayerColor | null;
        canPlay?: boolean;
        onPlay?: (pawnIndex: number) => void;
    } = $props();

    /** Time for one hop between neighbouring cells. */
    const STEP_MS = 170;
    const FINAL_PROGRESS = HOME_START + 3;
    const ALL_COLORS: PlayerColor[] = ["Blue", "Yellow", "Green", "Red"];
    const startColorByIndex = new Map(
        ALL_COLORS.map((color) => [START_INDEX[color], color] as const)
    );

    function cellFill(index: number): string {
        const startColor = startColorByIndex.get(index);
        if (startColor) return COLOR_HEX[startColor];
        if (RETURN_SQUARES.has(index)) return "#3a3a3a";
        if (JUMP_SQUARES.has(index)) return "#f08a24";
        return "#ffffff";
    }

    function cellTitle(index: number): string {
        const startColor = startColorByIndex.get(index);
        if (startColor) {
            return `Pole startowe (${COLOR_NAME_PL[startColor]}) — tu wchodzi pionek po wyrzuceniu 6`;
        }
        if (RETURN_SQUARES.has(index)) return "Powrót ↺ — cofa pionek na najbliższe pole startowe";
        if (JUMP_SQUARES.has(index)) return "Skok » — przenosi pionek na następne pomarańczowe pole";
        return "Zwykłe pole";
    }

    function selectable(color: PlayerColor, pawnIndex: number): boolean {
        return canPlay && color === myColor && game.availablePawns.includes(pawnIndex);
    }

    // ---- pawn movement animation -------------------------------------------------

    type Shown = { x: number; y: number; hop: number };
    let shown = $state<Record<string, Shown>>({});
    let previous: Record<string, number> = {};
    let runToken = 0;

    const keyOf = (color: PlayerColor, index: number) => `${color}${index}`;
    const center = ([x, y]: Cell): [number, number] => [x + 0.5, y + 0.5];
    const sleep = (ms: number) => new Promise((resolve) => setTimeout(resolve, ms));

    /** Cells a pawn visits going from one progress to another (special-square jumps included). */
    function path(color: PlayerColor, index: number, from: number, to: number, roll: number | null): Cell[] {
        if (from < 0 || to < 0 || !roll || from + roll > FINAL_PROGRESS) {
            return [pawnCell(color, index, to)];
        }
        const cells: Cell[] = [];
        for (let progress = from + 1; progress <= from + roll; progress++) {
            cells.push(pawnCell(color, index, progress));
        }
        if (from + roll !== to) {
            cells.push(pawnCell(color, index, to)); // bonus jump or return square
        }
        return cells;
    }

    function place(key: string, cell: Cell, hop: boolean) {
        const [x, y] = center(cell);
        const before = shown[key];
        shown[key] = { x, y, hop: (before?.hop ?? 0) + (hop ? 1 : 0) };
    }

    async function walk(key: string, cells: Cell[], delay: number, token: number) {
        if (delay) await sleep(delay);
        for (const cell of cells) {
            if (token !== runToken) return;
            place(key, cell, true);
            await sleep(STEP_MS);
        }
    }

    $effect(() => {
        const snapshot = game;
        untrack(() => {
            const token = ++runToken;
            const firstRender = Object.keys(previous).length === 0;
            const next: Record<string, number> = {};
            const moves: { key: string; cells: Cell[] }[] = [];
            const captures: { key: string; cells: Cell[] }[] = [];

            for (const color of snapshot.colors) {
                (snapshot.pawns[color] ?? []).forEach((progress, index) => {
                    const key = keyOf(color, index);
                    next[key] = progress;
                    const before = previous[key];
                    if (firstRender || before === undefined || before === progress) {
                        place(key, pawnCell(color, index, progress), false);
                    } else if (progress < 0) {
                        captures.push({ key, cells: [yardSlot(color, index)] });
                    } else {
                        const roll = color === snapshot.lastRollColor ? snapshot.lastRoll : null;
                        moves.push({ key, cells: path(color, index, before, progress, roll) });
                    }
                });
            }
            previous = next;

            const moverTime = Math.max(0, ...moves.map((move) => move.cells.length)) * STEP_MS;
            moves.forEach((move) => walk(move.key, move.cells, 0, token));
            captures.forEach((capture) => walk(capture.key, capture.cells, moverTime, token));
        });
    });

    type PawnView = { color: PlayerColor; index: number; x: number; y: number; hop: number };

    let pawns = $derived.by(() => {
        const views: PawnView[] = [];
        for (const color of game.colors) {
            (game.pawns[color] ?? []).forEach((progress, index) => {
                const fallback = center(pawnCell(color, index, progress));
                const position = shown[keyOf(color, index)];
                views.push({
                    color,
                    index,
                    x: position?.x ?? fallback[0],
                    y: position?.y ?? fallback[1],
                    hop: position?.hop ?? 0
                });
            });
        }
        // Selectable pawns last so they are drawn on top.
        return views.sort(
            (a, b) => Number(selectable(a.color, a.index)) - Number(selectable(b.color, b.index))
        );
    });
</script>

<div class="wrap">
    <svg viewBox="-0.2 -0.2 15.4 15.4" class="board" role="img" aria-label="Plansza">
        <rect x="-0.2" y="-0.2" width="15.4" height="15.4" fill="#f4ecd8" rx="0.3" />

        {#each ALL_COLORS as color}
            {@const [ox, oy] = YARD_ORIGIN[color]}
            <g>
                <title>Baza ({COLOR_NAME_PL[color]}) — pionki czekające na wystawienie</title>
                <rect
                    x={ox + 0.1}
                    y={oy + 0.1}
                    width="5.8"
                    height="5.8"
                    rx="0.4"
                    fill={COLOR_HEX[color]}
                    opacity={game.colors.includes(color) ? 0.9 : 0.25}
                />
                <rect x={ox + 0.8} y={oy + 0.8} width="4.4" height="4.4" rx="0.3" fill="#fff" />
                {#each Array.from({ length: PAWNS_PER_PLAYER }, (_, i) => i) as slot}
                    {@const [sx, sy] = yardSlot(color, slot)}
                    <circle cx={sx + 0.5} cy={sy + 0.5} r="0.42" fill={COLOR_HEX[color]} opacity="0.25" />
                {/each}
            </g>
            {#each HOME[color] as [hx, hy]}
                <rect
                    x={hx + 0.04}
                    y={hy + 0.04}
                    width="0.92"
                    height="0.92"
                    fill={COLOR_HEX[color]}
                    opacity="0.55"
                    stroke="#555"
                    stroke-width="0.04"
                >
                    <title>Dom ({COLOR_NAME_PL[color]}) — trzeba wejść dokładnym rzutem, tu pionek jest bezpieczny</title>
                </rect>
            {/each}
        {/each}

        <polygon points="6,6 9,6 7.5,7.5" fill={COLOR_HEX.Yellow} />
        <polygon points="9,6 9,9 7.5,7.5" fill={COLOR_HEX.Green} />
        <polygon points="9,9 6,9 7.5,7.5" fill={COLOR_HEX.Red} />
        <polygon points="6,9 6,6 7.5,7.5" fill={COLOR_HEX.Blue} />

        {#each TRACK as [x, y], index}
            <g>
                <title>{cellTitle(index)}</title>
                <rect
                    x={x + 0.04}
                    y={y + 0.04}
                    width="0.92"
                    height="0.92"
                    fill={cellFill(index)}
                    stroke="#555"
                    stroke-width="0.04"
                />
                {#if RETURN_SQUARES.has(index)}
                    <text x={x + 0.5} y={y + 0.68} class="mark" fill="#fff">↺</text>
                {:else if JUMP_SQUARES.has(index)}
                    <text x={x + 0.5} y={y + 0.68} class="mark" fill="#fff">»</text>
                {/if}
            </g>
        {/each}

        {#each pawns as pawn (pawn.color + pawn.index)}
            {@const active = selectable(pawn.color, pawn.index)}
            <g
                class="pawn"
                class:active
                style="transform: translate({pawn.x}px, {pawn.y}px)"
                role="button"
                tabindex={active ? 0 : -1}
                aria-disabled={!active}
                aria-label="Pionek {pawn.index + 1} ({COLOR_NAME_PL[pawn.color]})"
                onclick={() => active && onPlay?.(pawn.index)}
                onkeydown={(event) => active && event.key === "Enter" && onPlay?.(pawn.index)}
            >
                {#key pawn.hop}
                    <g class:hop={pawn.hop > 0}>
                        {#if active}
                            <circle r="0.48" fill="none" stroke="#111" stroke-width="0.08" class="halo" />
                        {/if}
                        <circle r="0.36" fill={COLOR_HEX[pawn.color]} stroke="#222" stroke-width="0.06" />
                        <circle r="0.14" fill="#fff" opacity="0.6" />
                    </g>
                {/key}
            </g>
        {/each}
    </svg>

    <ul class="legend" aria-label="Legenda">
        <li><span class="swatch" style="background: {COLOR_HEX.Blue}"></span><b>Pole startowe</b> — wyrzuć 6, aby wystawić tu pionek z bazy</li>
        <li><span class="swatch" style="background: #f08a24">»</span><b>Skok</b> — przenosi na następne pomarańczowe pole</li>
        <li><span class="swatch" style="background: #3a3a3a">↺</span><b>Powrót</b> — cofa na najbliższe pole startowe</li>
        <li><span class="swatch home" style="background: {COLOR_HEX.Green}"></span><b>Dom</b> — wejście dokładnym rzutem, nie można tu zbić</li>
        <li><span class="swatch yard"></span><b>Baza</b> — pionki czekające na wystawienie (tu wracają zbite)</li>
    </ul>
</div>

<style>
    .wrap {
        width: min(92vw, 600px);
    }
    .board {
        width: 100%;
        height: auto;
        display: block;
        user-select: none;
    }
    .mark {
        font-size: 0.55px;
        text-anchor: middle;
        font-weight: bold;
        pointer-events: none;
    }
    .pawn {
        transition: transform 0.16s ease-in-out;
    }
    .pawn.active {
        cursor: pointer;
    }
    .hop {
        animation: hop 0.17s ease-out;
    }
    @keyframes hop {
        50% {
            transform: translateY(-0.35px) scale(1.12);
        }
    }
    .halo {
        animation: pulse 1s ease-in-out infinite;
    }
    @keyframes pulse {
        50% {
            opacity: 0.2;
        }
    }
    .legend {
        list-style: none;
        padding: 0;
        margin: 0.75rem 0 0;
        display: grid;
        gap: 0.3rem;
        font-size: 0.9rem;
    }
    .swatch {
        display: inline-flex;
        align-items: center;
        justify-content: center;
        width: 1.1rem;
        height: 1.1rem;
        margin-right: 0.45rem;
        border: 1px solid #555;
        color: #fff;
        font-weight: bold;
        font-size: 0.8rem;
        vertical-align: middle;
    }
    .swatch.home {
        opacity: 0.55;
    }
    .swatch.yard {
        border-radius: 50%;
        background: #fff;
        box-shadow: inset 0 0 0 3px #bbb;
    }
</style>
