<script lang="ts">
	type RankingRow = {
		place: number;
		player_id: number;
		name: string;
		wins: number;
		losses: number;
	};

	type SortKey = 'place' | 'name' | 'wins' | 'losses' | 'games' | 'ratio';

	const { data } = $props<{
		data: { ranking: RankingRow[] };
	}>();

	const COLUMNS: { key: SortKey; label: string }[] = [
		{ key: 'place', label: 'Miejsce' },
		{ key: 'name', label: 'Gracz' },
		{ key: 'wins', label: 'Wygrane' },
		{ key: 'losses', label: 'Przegrane' },
		{ key: 'games', label: 'Gry' },
		{ key: 'ratio', label: '% wygranych' }
	];

	let sortKey = $state<SortKey>('place');
	let ascending = $state(true);

	function games(row: RankingRow) {
		return row.wins + row.losses;
	}

	function ratio(row: RankingRow) {
		return games(row) === 0 ? 0 : row.wins / games(row);
	}

	function value(row: RankingRow, key: SortKey): number | string {
		switch (key) {
			case 'games':
				return games(row);
			case 'ratio':
				return ratio(row);
			default:
				return row[key];
		}
	}

	let rows = $derived(
		[...data.ranking].sort((a, b) => {
			const left = value(a, sortKey);
			const right = value(b, sortKey);
			const order =
				typeof left === 'string'
					? left.localeCompare(right as string, 'pl')
					: left - (right as number);
			// ties fall back to the official place
			return (ascending ? order : -order) || a.place - b.place;
		})
	);

	function sortBy(key: SortKey) {
		if (sortKey === key) {
			ascending = !ascending;
		} else {
			sortKey = key;
			// text and place read naturally ascending, numbers best-first
			ascending = key === 'place' || key === 'name';
		}
	}
</script>

<main>
	<h1>Ranking — TOP 10</h1>

	{#if data.ranking.length === 0}
		<p>Brak graczy w rankingu.</p>
	{:else}
		<table class="card">
			<thead>
				<tr>
					{#each COLUMNS as column}
						<th aria-sort={sortKey === column.key ? (ascending ? 'ascending' : 'descending') : 'none'}>
							<button class="sort" onclick={() => sortBy(column.key)}>
								{column.label}
								<span class="arrow">{sortKey === column.key ? (ascending ? '▲' : '▼') : '↕'}</span>
							</button>
						</th>
					{/each}
				</tr>
			</thead>
			<tbody>
				{#each rows as player (player.player_id)}
					<tr>
						<td>{player.place}</td>
						<td>{player.name}</td>
						<td>{player.wins}</td>
						<td>{player.losses}</td>
						<td>{games(player)}</td>
						<td>{Math.round(ratio(player) * 100)}%</td>
					</tr>
				{/each}
			</tbody>
		</table>
	{/if}
</main>

<style>
	main {
		max-width: 800px;
		margin: 0 auto;
		padding: 1rem;
	}
	table {
		width: 100%;
		border-collapse: collapse;
		padding: 0;
	}
	th,
	td {
		padding: 0.5rem 0.75rem;
		text-align: left;
		border-bottom: 1px solid #eee;
	}
	.sort {
		border: none;
		background: none;
		padding: 0;
		font-weight: bold;
	}
	.arrow {
		color: #999;
		font-size: 0.8em;
	}
	tbody tr:hover {
		background: #faf7f0;
	}
</style>
