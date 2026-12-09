<script lang="ts">
    import { enhance } from "$app/forms";
    import { invalidateAll } from "$app/navigation";
    import { onMount } from "svelte";

    let { data, form } = $props();

    onMount(() => {
        const timer = setInterval(() => invalidateAll(), 5000);
        return () => clearInterval(timer);
    });
</script>

<main>
    <h1>Lobby</h1>
    <section class="card">
        <h2>Nowe lobby</h2>
        <form action="?/createLobby" method="POST" use:enhance class="row">
            <input type="text" name="name" placeholder="Nazwa" required maxlength="40" />
            <input type="text" name="password" placeholder="Hasło (opcjonalne)" />
            <label>
                Graczy:
                <select name="maxPlayers">
                    <option value="2">2</option>
                    <option value="3">3</option>
                    <option value="4" selected>4</option>
                </select>
            </label>
            <button type="submit" class="primary">Stwórz</button>
        </form>
        {#if form?.error}
            <p class="error">{form.message}</p>
        {/if}
    </section>

    <h2>Dostępne gry</h2>
    {#if data.lobbies.length === 0}
        <p class="hint">Brak otwartych lobby — stwórz własne.</p>
    {/if}
    <ul class="lobbies">
        {#each data.lobbies as lobby (lobby.lobbyId)}
            <li class="card">
                <div>
                    <b>{lobby.name}</b>
                    {#if lobby.passwordProtected}🔒{/if}
                    <div class="hint">{lobby.players.length}/{lobby.maxPlayers} graczy · {lobby.players.map((p) => p.username).join(", ")}</div>
                </div>
                <form action="/lobby/{lobby.lobbyId}?/join" method="POST" use:enhance class="row">
                    {#if lobby.passwordProtected}
                        <input type="password" name="password" placeholder="Hasło" />
                    {/if}
                    <button type="submit">Dołącz</button>
                </form>
            </li>
        {/each}
    </ul>
</main>

<style>
    main {
        max-width: 800px;
        margin: 0 auto;
        padding: 1rem;
    }
    .row {
        display: flex;
        gap: 0.5rem;
        flex-wrap: wrap;
        align-items: center;
    }
    .lobbies {
        list-style: none;
        padding: 0;
        display: grid;
        gap: 0.6rem;
    }
    .lobbies li {
        display: flex;
        justify-content: space-between;
        align-items: center;
        gap: 1rem;
        flex-wrap: wrap;
    }
    .hint {
        color: #666;
        font-size: 0.9rem;
    }
    .error {
        color: #b00020;
    }
    select {
        font: inherit;
        padding: 0.3rem;
    }
</style>
