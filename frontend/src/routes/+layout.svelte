<script lang="ts">
	import favicon from '$lib/assets/favicon.svg';
	import LogountButton from '$lib/components/LogountButton.svelte';

	let { data, children } = $props();
</script>

<svelte:head>
	<link rel="icon" href={favicon} />
	<title>Turbo Chińczyk</title>
</svelte:head>

<nav id="navbar">
	<a href="/" class="brand">🎲 Turbo Chińczyk</a>
	<div class="links">
		{#if data.user}
			<a href="/lobby/lobbies">Lobby</a>
		{/if}
		<a href="/leaderboard">Ranking</a>
	</div>
	<div class="user">
		{#if data.user}
			<span>zalogowano jako <b>{data.user.name}</b></span><LogountButton></LogountButton>
		{:else}
			<a href="/login">Logowanie</a>
			<a href="/register">Rejestracja</a>
		{/if}
	</div>
</nav>

{@render children()}

<style>
	:global(body) {
		margin: 0;
		font-family: system-ui, -apple-system, 'Segoe UI', Roboto, sans-serif;
		background: #faf7f0;
		color: #222;
	}
	:global(a) {
		color: #2f6fde;
	}
	:global(button),
	:global(a.button) {
		font: inherit;
		padding: 0.45rem 0.9rem;
		border: 1px solid #888;
		border-radius: 8px;
		background: #fff;
		color: #222;
		cursor: pointer;
		text-decoration: none;
		display: inline-block;
	}
	:global(button:disabled) {
		opacity: 0.5;
		cursor: not-allowed;
	}
	:global(button.primary),
	:global(a.button.primary) {
		background: #2f6fde;
		border-color: #2f6fde;
		color: #fff;
	}
	:global(button.danger) {
		border-color: #d83a3a;
		color: #d83a3a;
	}
	:global(input) {
		font: inherit;
		padding: 0.4rem 0.6rem;
		border: 1px solid #aaa;
		border-radius: 6px;
	}
	:global(.card) {
		background: #fff;
		border: 1px solid #ddd;
		border-radius: 12px;
		padding: 1rem 1.25rem;
	}
	#navbar {
		display: flex;
		align-items: center;
		justify-content: space-between;
		gap: 1rem;
		padding: 0.6rem 1rem;
		border-bottom: 1px solid #ddd;
		background: #fff;
		flex-wrap: wrap;
	}
	.brand {
		font-weight: bold;
		text-decoration: none;
		color: #222;
	}
	.links,
	.user {
		display: flex;
		gap: 1rem;
		align-items: center;
	}
</style>
