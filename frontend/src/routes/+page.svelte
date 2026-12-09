<script lang="ts">
    let { data } = $props();
</script>

<main class="hero">
    <h1>Turbo Chińczyk</h1>
    <p>Klasyczny chińczyk online dla 2–4 graczy. Wystaw pionki szóstką, zbijaj rywali i doprowadź wszystkie cztery pionki do domu.</p>
    {#if data.user}
        <a class="button primary" href="/lobby/lobbies">Zagraj</a>
    {:else}
        <a class="button primary" href="/login">Zaloguj się</a>
        <a class="button" href="/register">Załóż konto</a>
    {/if}
    <section class="rules card">
        <h2>Zasady w skrócie</h2>
        <ul>
            <li>Szóstka wystawia pionek na pole startowe i daje kolejny rzut.</li>
            <li>Bez pionków na planszy masz 3 próby wyrzucenia szóstki.</li>
            <li>Wejście na pole rywala zbija jego pionek do bazy.</li>
            <li>Pomarańczowe pole <b>»</b> przenosi na następne pomarańczowe, ciemne <b>↺</b> cofa na pole startowe.</li>
            <li>Do domu trzeba wejść dokładnym rzutem. Wygrywa, kto pierwszy wprowadzi 4 pionki.</li>
            <li>Na ruch masz 45 s — potem gra rusza się za ciebie.</li>
        </ul>
    </section>
</main>

<style>
    .hero {
        max-width: 720px;
        margin: 2rem auto;
        padding: 0 1rem;
    }
    .rules {
        margin-top: 2rem;
    }
</style>
