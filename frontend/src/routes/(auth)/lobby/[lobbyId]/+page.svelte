<script lang="ts">
    import { onDestroy, onMount } from "svelte";
    import { enhance } from "$app/forms";
    import {
        connectToLobby,
        lobby,
        game,
        lastCommandError,
        connectionStatus,
        pendingCommands,
        setReady,
        startGame,
        rollDice,
        playPawn,
        disconnect
    } from "$lib/game/websocket";
    import Board from "$lib/components/Board.svelte";
    import Dice from "$lib/components/Dice.svelte";
    import GameOver from "$lib/components/GameOver.svelte";
    import { COLOR_HEX, COLOR_NAME_PL } from "$lib/game/boardLayout";

    let { data } = $props();
    let leaving = $state(false);
    let deleting = $state(false);

    onMount(() => {
        connectToLobby(data.LobbyInfo.lobbyId);
    });

    onDestroy(disconnect);

    let current = $derived($lobby ?? data.LobbyInfo);
    let isHost = $derived(current.hostId === data.user.id);
    let me = $derived(current.players.find((player) => player.userId === data.user.id));
    let connected = $derived($connectionStatus === "connected");
    let busy = $derived($pendingCommands.size > 0);

    let mySeat = $derived($game?.seats.find((seat) => seat.userId === data.user.id) ?? null);
    let turnSeat = $derived($game?.seats.find((seat) => seat.color === $game?.game.turn) ?? null);
    let myTurn = $derived(
        !!$game && $game.game.status === "PLAYING" && mySeat?.color === $game.game.turn
    );
    let canRoll = $derived(myTurn && connected && !busy && $game?.game.diceRoll == null);
    let canPlay = $derived(myTurn && connected && !busy && $game?.game.diceRoll != null);
    let lastRollSeat = $derived(
        $game?.seats.find((seat) => seat.color === $game?.game.lastRollColor) ?? null
    );

    function confirmLeave(event: SubmitEvent) {
        const inGame = current.status === "PLAYING";
        const question = inGame ? "Opuścić grę? Zostanie uznana za przegraną." : "Opuścić lobby?";
        if (leaving || !window.confirm(question)) {
            event.preventDefault();
            return;
        }
        leaving = true;
        disconnect();
    }

    function confirmDelete(event: SubmitEvent) {
        if (deleting || !window.confirm("Usunąć lobby?")) {
            event.preventDefault();
            return;
        }
        deleting = true;
        disconnect();
    }
</script>

<main>
    <header>
        <h1>{current.name}</h1>
        <span class="conn conn-{$connectionStatus}">{$connectionStatus === "connected" ? "połączono" : $connectionStatus === "connecting" ? "łączenie…" : "rozłączono"}</span>
    </header>

    {#if $lastCommandError}
        <p class="error">{$lastCommandError}</p>
    {/if}

    {#if current.status === "WAITING"}
        <section class="card">
            <h2>Gracze ({current.players.length}/{current.maxPlayers})</h2>
            <ul class="players">
                {#each current.players as player}
                    <li>
                        <span class="dot" class:online={player.online}></span>
                        {player.username}
                        {#if player.userId === current.hostId}<small>(host)</small>{/if}
                        <span class="ready" class:yes={player.ready}>{player.ready ? "gotowy" : "niegotowy"}</span>
                    </li>
                {/each}
            </ul>
            <div class="actions">
                {#if me}
                    <button onclick={() => setReady(!me?.ready)} disabled={!connected || busy}>
                        {me.ready ? "Nie jestem gotowy" : "Gotowy"}
                    </button>
                {/if}
                {#if isHost}
                    <button
                        class="primary"
                        onclick={() => startGame()}
                        disabled={!connected || busy || current.players.length < 2 || current.players.some((p) => !p.ready)}
                    >Rozpocznij grę</button>
                {/if}
            </div>
            {#if isHost && current.players.length < 2}
                <p class="hint">Potrzeba co najmniej 2 graczy.</p>
            {/if}
        </section>
    {:else if $game}
        <div class="game">
            <Board game={$game.game} myColor={mySeat?.color ?? null} {canPlay} onPlay={(i) => playPawn(i)} />

            <aside class="card side">
                {#if $game.game.status === "PLAYING"}
                    <p class="turn">
                        Tura:
                        <span class="dot big" style="background: {COLOR_HEX[$game.game.turn]}"></span>
                        <b>{myTurn ? "Ty" : turnSeat?.username}</b>
                    </p>
                    <div class="dice-row">
                        <Dice
                            value={$game.game.diceRoll ?? $game.game.lastRoll}
                            rollKey={$game.game.rollNumber}
                            color={$game.game.lastRollColor ? COLOR_HEX[$game.game.lastRollColor] : "#333"}
                        />
                        <button class="primary" onclick={() => rollDice()} disabled={!canRoll}>Rzuć kostką</button>
                    </div>
                    {#if canPlay}
                        <p class="hint">Wybierz podświetlony pionek.</p>
                    {:else if $game.game.lastRoll && lastRollSeat}
                        <p class="hint">Ostatni rzut: {$game.game.lastRoll} ({lastRollSeat.userId === data.user.id ? "ty" : lastRollSeat.username})</p>
                    {/if}
                {:else}
                    <GameOver state={$game} myUserId={data.user.id} />
                    <div class="actions after-game">
                        <form action="?/leave" method="POST" use:enhance onsubmit={() => disconnect()}>
                            <input type="hidden" name="redirectTo" value="/lobby/lobbies" />
                            <button type="submit" class="primary">Lista lobby</button>
                        </form>
                        <form action="?/leave" method="POST" use:enhance onsubmit={() => disconnect()}>
                            <input type="hidden" name="redirectTo" value="/leaderboard" />
                            <button type="submit">Ranking</button>
                        </form>
                    </div>
                {/if}

                <h3>Gracze</h3>
                <ul class="players">
                    {#each $game.seats as seat}
                        {@const player = current.players.find((p) => p.userId === seat.userId)}
                        <li>
                            <span class="dot big" style="background: {COLOR_HEX[seat.color]}"></span>
                            {seat.username}
                            <small>{COLOR_NAME_PL[seat.color]}</small>
                            {#if $game.game.forfeited.includes(seat.color)}
                                <small>(opuścił)</small>
                            {:else if $game.game.finished.includes(seat.color) && $game.game.status === "PLAYING"}
                                <small>(ukończył)</small>
                            {:else if player && !player.online}
                                <small>(offline)</small>
                            {/if}
                        </li>
                    {/each}
                </ul>
            </aside>
        </div>
    {:else}
        <p>Ładowanie gry…</p>
    {/if}

    {#if current.status !== "FINISHED"}
    <div class="actions bottom">
        <form action="?/leave" method="POST" use:enhance onsubmit={confirmLeave}>
            <button type="submit" disabled={leaving}>
                {leaving ? "Wychodzenie…" : "Opuść lobby"}
            </button>
        </form>
        {#if isHost && current.status !== "PLAYING"}
            <form action="?/delete" method="POST" use:enhance onsubmit={confirmDelete}>
                <button type="submit" class="danger" disabled={deleting}>{deleting ? "Usuwanie…" : "Usuń lobby"}</button>
            </form>
        {/if}
    </div>
    {/if}
</main>

<style>
    main {
        max-width: 1000px;
        margin: 0 auto;
        padding: 1rem;
    }
    header {
        display: flex;
        align-items: baseline;
        gap: 1rem;
    }
    .conn {
        font-size: 0.85rem;
        color: #888;
    }
    .conn-connected {
        color: #2e9e4f;
    }
    .error {
        color: #b00020;
        font-weight: bold;
    }
    .game {
        display: flex;
        flex-wrap: wrap;
        gap: 1.5rem;
        align-items: flex-start;
    }
    .side {
        flex: 1;
        min-width: 240px;
    }
    .turn {
        font-size: 1.2rem;
    }
    .dice-row {
        display: flex;
        align-items: center;
        gap: 1rem;
    }
    .players {
        list-style: none;
        padding: 0;
    }
    .players li {
        margin: 0.35rem 0;
    }
    .dot {
        display: inline-block;
        width: 0.6rem;
        height: 0.6rem;
        border-radius: 50%;
        background: #bbb;
        margin-right: 0.3rem;
        vertical-align: middle;
    }
    .dot.online {
        background: #2e9e4f;
    }
    .dot.big {
        width: 0.9rem;
        height: 0.9rem;
    }
    .ready {
        margin-left: 0.5rem;
        font-size: 0.85rem;
        color: #b00020;
    }
    .ready.yes {
        color: #2e9e4f;
    }
    .actions {
        display: flex;
        gap: 0.5rem;
        flex-wrap: wrap;
    }
    .bottom {
        margin-top: 1.5rem;
    }
    .after-game {
        margin-top: 1rem;
    }
    .hint {
        color: #666;
    }
    small {
        color: #777;
    }
</style>
