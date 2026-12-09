<script lang="ts">
    let { value = null, color = "#333" }: { value?: number | null; color?: string } = $props();

    const PIPS: Record<number, [number, number][]> = {
        1: [[50, 50]],
        2: [[28, 28], [72, 72]],
        3: [[28, 28], [50, 50], [72, 72]],
        4: [[28, 28], [72, 28], [28, 72], [72, 72]],
        5: [[28, 28], [72, 28], [50, 50], [28, 72], [72, 72]],
        6: [[28, 25], [72, 25], [28, 50], [72, 50], [28, 75], [72, 75]]
    };
</script>

<svg viewBox="0 0 100 100" class="dice" aria-label={value ? `Kostka: ${value}` : "Kostka"}>
    <rect x="4" y="4" width="92" height="92" rx="16" fill="#fff" stroke={color} stroke-width="6" />
    {#if value}
        {#key value}
            <g class="pips">
                {#each PIPS[value] as [cx, cy]}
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
    }
    .pips {
        animation: pop 0.25s ease-out;
        transform-origin: 50px 50px;
    }
    @keyframes pop {
        from {
            transform: scale(0.4) rotate(-40deg);
            opacity: 0;
        }
    }
</style>
