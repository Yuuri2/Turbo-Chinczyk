<script lang="ts">
    import type { GameState } from "$lib/game/message";
    import { COLOR_HEX } from "$lib/game/boardLayout";

    let { state, myUserId }: { state: GameState; myUserId: number } = $props();

    let ranking = $derived(
        state.game.ranking.map((color) => ({
            color,
            seat: state.seats.find((seat) => seat.color === color),
            forfeited: state.game.forfeited.includes(color)
        }))
    );
    let iWon = $derived(ranking[0]?.seat?.userId === myUserId);
</script>

<section class="game-over">
    <h2>{iWon ? "Wygrałeś! 🎉" : "Koniec gry"}</h2>
    <ol>
        {#each ranking as place}
            <li>
                <span class="dot" style="background: {COLOR_HEX[place.color]}"></span>
                <b>{place.seat?.username ?? place.color}</b>
                {#if place.forfeited}<small>(opuścił grę)</small>{/if}
            </li>
        {/each}
    </ol>
</section>

<style>
    .game-over {
        padding: 1rem 1.5rem;
        border: 2px solid #333;
        border-radius: 12px;
        background: #fffbea;
        max-width: 420px;
    }
    li {
        margin: 0.3rem 0;
        font-size: 1.1rem;
    }
    .dot {
        display: inline-block;
        width: 0.9rem;
        height: 0.9rem;
        border-radius: 50%;
        margin-right: 0.4rem;
        vertical-align: middle;
    }
</style>
