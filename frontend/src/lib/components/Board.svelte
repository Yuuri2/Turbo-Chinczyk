<script lang="ts">
    import type { GameSnapshot, PlayerColor } from "$lib/game/message";
    import {
        COLOR_HEX,
        HOME,
        JUMP_SQUARES,
        PAWNS_PER_PLAYER,
        RETURN_SQUARES,
        START_INDEX,
        TRACK,
        YARD_ORIGIN,
        pawnCell,
        yardSlot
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

    function selectable(color: PlayerColor, pawnIndex: number): boolean {
        return canPlay && color === myColor && game.availablePawns.includes(pawnIndex);
    }

    type PawnView = { color: PlayerColor; index: number; x: number; y: number };

    let pawns = $derived.by(() => {
        const views: PawnView[] = [];
        for (const color of game.colors) {
            const progresses = game.pawns[color] ?? [];
            progresses.forEach((progress, index) => {
                const [x, y] = pawnCell(color, index, progress);
                views.push({ color, index, x: x + 0.5, y: y + 0.5 });
            });
        }
        // Selectable pawns last so they are drawn on top.
        return views.sort(
            (a, b) => Number(selectable(a.color, a.index)) - Number(selectable(b.color, b.index))
        );
    });
</script>

<svg viewBox="-0.2 -0.2 15.4 15.4" class="board" role="img" aria-label="Plansza">
    <rect x="-0.2" y="-0.2" width="15.4" height="15.4" fill="#f4ecd8" rx="0.3" />

    {#each ALL_COLORS as color}
        {@const [ox, oy] = YARD_ORIGIN[color]}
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
            />
        {/each}
    {/each}

    <polygon points="6,6 9,6 7.5,7.5" fill={COLOR_HEX.Yellow} />
    <polygon points="9,6 9,9 7.5,7.5" fill={COLOR_HEX.Green} />
    <polygon points="9,9 6,9 7.5,7.5" fill={COLOR_HEX.Red} />
    <polygon points="6,9 6,6 7.5,7.5" fill={COLOR_HEX.Blue} />

    {#each TRACK as [x, y], index}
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
            aria-label="Pionek {pawn.index + 1} ({pawn.color})"
            onclick={() => active && onPlay?.(pawn.index)}
            onkeydown={(event) => active && event.key === "Enter" && onPlay?.(pawn.index)}
        >
            {#if active}
                <circle r="0.48" fill="none" stroke="#111" stroke-width="0.08" class="halo" />
            {/if}
            <circle r="0.36" fill={COLOR_HEX[pawn.color]} stroke="#222" stroke-width="0.06" />
            <circle r="0.14" fill="#fff" opacity="0.6" />
        </g>
    {/each}
</svg>

<style>
    .board {
        width: min(92vw, 600px);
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
        transition: transform 0.35s ease;
    }
    .pawn.active {
        cursor: pointer;
    }
    .halo {
        animation: pulse 1s ease-in-out infinite;
    }
    @keyframes pulse {
        50% {
            opacity: 0.2;
        }
    }
</style>
