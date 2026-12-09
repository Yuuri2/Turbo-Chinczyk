<script lang="ts">
    import { untrack } from "svelte";

    let {
        value = null,
        rollKey = 0,
        color = "#333"
    }: {
        value?: number | null;
        /** Changes on every new roll; a change starts the rolling animation. */
        rollKey?: number;
        color?: string;
    } = $props();

    const ROLL_MS = 650;
    const FACE_MS = 70;

    const PIPS: Record<number, [number, number][]> = {
        1: [[50, 50]],
        2: [[28, 28], [72, 72]],
        3: [[28, 28], [50, 50], [72, 72]],
        4: [[28, 28], [72, 28], [28, 72], [72, 72]],
        5: [[28, 28], [72, 28], [50, 50], [28, 72], [72, 72]],
        6: [[28, 25], [72, 25], [28, 50], [72, 50], [28, 75], [72, 75]]
    };

    let rolling = $state(false);
    let face = $state<number | null>(null);
    let seenKey: number | null = null;

    $effect(() => {
        const key = rollKey;
        untrack(() => {
            // First render shows the current value without replaying an old roll.
            if (seenKey === null || key === seenKey) {
                seenKey = key;
                return;
            }
            seenKey = key;
            rolling = true;
            const spin = setInterval(() => {
                face = 1 + Math.floor(Math.random() * 6);
            }, FACE_MS);
            setTimeout(() => {
                clearInterval(spin);
                rolling = false;
            }, ROLL_MS);
        });
    });

    let shownValue = $derived(rolling ? face : value);
</script>

<svg
    viewBox="0 0 100 100"
    class="dice"
    class:rolling
    aria-label={value ? `Kostka: ${value}` : "Kostka"}
>
    <rect x="4" y="4" width="92" height="92" rx="16" fill="#fff" stroke={color} stroke-width="6" />
    {#if shownValue}
        {#key rolling ? "rolling" : shownValue}
            <g class="pips" class:settle={!rolling}>
                {#each PIPS[shownValue] as [cx, cy]}
                    <circle {cx} {cy} r="9" fill="#222" />
                {/each}
            </g>
        {/key}
    {:else}
        <text x="50" y="62" text-anchor="middle" font-size="36" fill="#999">?</text>
    {/if}
</svg>

<style>
    .dice {
        width: 64px;
        height: 64px;
        transform-origin: 50% 50%;
    }
    .dice.rolling {
        animation: tumble 0.65s ease-out;
    }
    .settle {
        animation: pop 0.25s ease-out;
        transform-origin: 50px 50px;
    }
    @keyframes tumble {
        0% {
            transform: translate(0, 0) rotate(0);
        }
        25% {
            transform: translate(-6px, -10px) rotate(-120deg);
        }
        50% {
            transform: translate(5px, -4px) rotate(-240deg);
        }
        75% {
            transform: translate(-3px, -2px) rotate(-330deg);
        }
        100% {
            transform: translate(0, 0) rotate(-360deg);
        }
    }
    @keyframes pop {
        from {
            transform: scale(0.6);
        }
    }
</style>
