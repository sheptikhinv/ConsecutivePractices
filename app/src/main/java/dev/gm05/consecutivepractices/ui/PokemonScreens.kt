package dev.gm05.consecutivepractices.ui

import androidx.annotation.StringRes
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.pulltorefresh.PullToRefreshBox
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.runtime.snapshotFlow
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import coil3.compose.AsyncImage
import dev.gm05.consecutivepractices.R
import dev.gm05.consecutivepractices.domain.Pokemon
import dev.gm05.consecutivepractices.domain.PokemonSummary
import kotlinx.coroutines.flow.first

private const val PREFETCH_DISTANCE = 4

@OptIn(ExperimentalMaterial3Api::class)
@Composable
internal fun PokemonList(
    state: CatalogState,
    filtered: Boolean,
    onLoadNextPage: () -> Unit,
    onRefresh: () -> Unit,
    onPokemonClick: (Int) -> Unit,
) {
    val listState = rememberLazyListState()
    val loadNextPage by rememberUpdatedState(onLoadNextPage)
    val canPrefetch = state.pokemon.isNotEmpty() && state.nextOffset != null &&
        !state.isLoading && !state.isRefreshing && !state.hasError
    if (canPrefetch) {
        val prefetchIndex = (state.pokemon.lastIndex - PREFETCH_DISTANCE).coerceAtLeast(0)
        LaunchedEffect(listState, state.nextOffset, prefetchIndex) {
            snapshotFlow { listState.layoutInfo.visibleItemsInfo.lastOrNull()?.index }
                .first { index -> index != null && index >= prefetchIndex }
            loadNextPage()
        }
    }

    PullToRefreshBox(
        isRefreshing = state.isRefreshing,
        onRefresh = onRefresh,
        modifier = Modifier.fillMaxSize(),
    ) {
        LazyColumn(
            state = listState,
            modifier = Modifier.fillMaxSize(),
            contentPadding = PaddingValues(start = 16.dp, end = 16.dp, top = 8.dp, bottom = 16.dp),
            verticalArrangement = Arrangement.spacedBy(8.dp),
        ) {
            if (state.pokemon.isEmpty() && !state.isRefreshing) {
                item {
                    val modifier = Modifier.fillParentMaxSize()
                    when {
                        state.isLoading -> LoadingPokemon(modifier)
                        state.hasError -> PokemonLoadError(
                            message = R.string.pokemon_list_error,
                            onRetry = onLoadNextPage,
                            modifier = modifier,
                        )
                        else -> Box(modifier, contentAlignment = Alignment.Center) {
                            val message = if (filtered) R.string.pokemon_filter_empty else R.string.pokemon_list_empty
                            Text(stringResource(message))
                        }
                    }
                }
            }
            items(state.pokemon, key = { it.id }) { item ->
                PokemonListItem(item, onClick = { onPokemonClick(item.id) })
            }
            if (state.pokemon.isNotEmpty()) {
                when {
                    state.isLoading -> item {
                        LoadingPokemon(Modifier.fillMaxWidth().padding(16.dp))
                    }
                    state.hasError -> item {
                        PokemonLoadError(
                            message = R.string.pokemon_page_error,
                            onRetry = onLoadNextPage,
                            modifier = Modifier.fillMaxWidth().padding(16.dp),
                        )
                    }
                }
            }
        }
    }
}

@Composable
internal fun FavoritePokemonList(
    state: FavoritesState,
    onRetry: () -> Unit,
    onPokemonClick: (Int) -> Unit,
) {
    val fullscreen = Modifier.fillMaxSize()
    when (state) {
        FavoritesState.Loading -> LoadingPokemon(fullscreen)
        FavoritesState.Error -> PokemonLoadError(R.string.favorites_load_error, onRetry, fullscreen)
        is FavoritesState.Loaded -> {
            if (state.entries.isEmpty()) {
                Box(fullscreen, contentAlignment = Alignment.Center) {
                    Text(stringResource(R.string.favorites_empty))
                }
            } else {
                LazyColumn(
                    modifier = fullscreen,
                    contentPadding = PaddingValues(start = 16.dp, end = 16.dp, top = 8.dp, bottom = 16.dp),
                    verticalArrangement = Arrangement.spacedBy(8.dp),
                ) {
                    items(state.entries, key = { it.pokemon.summary.id }) { item ->
                        val pokemon = item.pokemon.summary
                        PokemonListItem(pokemon, item.sprite) { onPokemonClick(pokemon.id) }
                    }
                }
            }
        }
    }
}

@Composable
private fun PokemonListItem(pokemon: PokemonSummary, sprite: Any? = pokemon.spriteUrl, onClick: () -> Unit) {
    Card(
        onClick = onClick,
        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surfaceContainer),
    ) {
        Row(
            modifier = Modifier.fillMaxWidth().padding(end = 16.dp),
            horizontalArrangement = Arrangement.spacedBy(8.dp),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            PokemonSprite(sprite, Modifier.size(80.dp))
            Column(
                modifier = Modifier.weight(1f).padding(vertical = 8.dp),
                verticalArrangement = Arrangement.spacedBy(4.dp),
            ) {
                Text(pokemon.name, style = MaterialTheme.typography.titleMedium)
                PokemonTypes(pokemon.types)
            }
            PokemonNumber(pokemon.id)
        }
    }
}

@Composable
internal fun LoadingPokemon(modifier: Modifier) {
    Box(modifier, contentAlignment = Alignment.Center) {
        CircularProgressIndicator()
    }
}

@Composable
internal fun PokemonLoadError(@StringRes message: Int, onRetry: () -> Unit, modifier: Modifier) {
    Box(modifier.padding(24.dp), contentAlignment = Alignment.Center) {
        Column(horizontalAlignment = Alignment.CenterHorizontally) {
            Text(stringResource(message))
            TextButton(onClick = onRetry) {
                Text(stringResource(R.string.retry))
            }
        }
    }
}

@Composable
internal fun PokemonDetails(pokemon: Pokemon, sprite: Any?) {
    val summary = pokemon.summary
    val stats = pokemon.stats
    val statRows = listOf(
        R.string.stat_hp to stats.hp,
        R.string.stat_attack to stats.attack,
        R.string.stat_defense to stats.defense,
        R.string.stat_special_attack to stats.specialAttack,
        R.string.stat_special_defense to stats.specialDefense,
        R.string.stat_speed to stats.speed,
    )

    LazyColumn(
        modifier = Modifier.fillMaxSize(),
        contentPadding = PaddingValues(start = 16.dp, end = 16.dp, top = 8.dp, bottom = 24.dp),
        verticalArrangement = Arrangement.spacedBy(16.dp),
    ) {
        item {
            Surface(
                color = MaterialTheme.colorScheme.primaryContainer,
                shape = MaterialTheme.shapes.large,
            ) {
                Box(
                    modifier = Modifier.fillMaxWidth(),
                    contentAlignment = Alignment.Center,
                ) {
                    PokemonSprite(sprite, Modifier.size(176.dp))
                    Box(modifier = Modifier.align(Alignment.TopEnd).padding(16.dp)) {
                        PokemonNumber(summary.id)
                    }
                }
            }
        }
        item { PokemonTypes(summary.types) }
        item {
            Row(horizontalArrangement = Arrangement.spacedBy(12.dp)) {
                Measurement(
                    label = stringResource(R.string.pokemon_height),
                    value = stringResource(R.string.pokemon_height_value, pokemon.heightDm / 10f),
                    modifier = Modifier.weight(1f),
                )
                Measurement(
                    label = stringResource(R.string.pokemon_weight),
                    value = stringResource(R.string.pokemon_weight_value, pokemon.weightHg / 10f),
                    modifier = Modifier.weight(1f),
                )
            }
        }
        item {
            Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                Text(stringResource(R.string.base_stats), style = MaterialTheme.typography.titleMedium)
                statRows.forEach { (label, value) ->
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        Text(
                            text = stringResource(label),
                            modifier = Modifier.weight(1f).padding(end = 8.dp),
                            style = MaterialTheme.typography.bodyMedium,
                        )
                        LinearProgressIndicator(
                            progress = { value / 255f },
                            modifier = Modifier.weight(1.2f),
                        )
                        Text(
                            text = value.toString(),
                            modifier = Modifier.padding(start = 10.dp),
                            style = MaterialTheme.typography.labelLarge,
                            fontFamily = FontFamily.Monospace,
                        )
                    }
                }
            }
        }
        if (pokemon.evolutionPaths.isNotEmpty()) item {
            Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                Text(stringResource(R.string.evolution), style = MaterialTheme.typography.titleMedium)
                pokemon.evolutionPaths.forEach { path ->
                    FlowRow(
                        horizontalArrangement = Arrangement.spacedBy(8.dp),
                        verticalArrangement = Arrangement.spacedBy(4.dp),
                    ) {
                        path.forEachIndexed { index, stage ->
                            Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                                if (index > 0) Text("→")
                                Text(
                                    text = stage,
                                    fontWeight = if (stage == summary.name) FontWeight.Bold else FontWeight.Normal,
                                )
                            }
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun PokemonSprite(sprite: Any?, modifier: Modifier) {
    val fallback = painterResource(R.drawable.ic_catalog)
    AsyncImage(
        model = sprite,
        error = fallback,
        fallback = fallback,
        contentDescription = null,
        modifier = modifier,
    )
}

@Composable
private fun PokemonNumber(id: Int) {
    Text(
        text = stringResource(R.string.pokemon_number, id),
        style = MaterialTheme.typography.labelMedium,
        fontFamily = FontFamily.Monospace,
    )
}

internal val pokemonTypeLabels = mapOf(
    "grass" to R.string.type_grass,
    "poison" to R.string.type_poison,
    "fire" to R.string.type_fire,
    "flying" to R.string.type_flying,
    "water" to R.string.type_water,
    "bug" to R.string.type_bug,
    "normal" to R.string.type_normal,
    "electric" to R.string.type_electric,
    "fighting" to R.string.type_fighting,
    "ground" to R.string.type_ground,
    "rock" to R.string.type_rock,
    "ghost" to R.string.type_ghost,
    "steel" to R.string.type_steel,
    "psychic" to R.string.type_psychic,
    "ice" to R.string.type_ice,
    "dragon" to R.string.type_dragon,
    "dark" to R.string.type_dark,
    "fairy" to R.string.type_fairy,
    "stellar" to R.string.type_stellar,
)

@Composable
private fun PokemonTypes(types: List<String>) {
    FlowRow(
        horizontalArrangement = Arrangement.spacedBy(4.dp),
        verticalArrangement = Arrangement.spacedBy(4.dp),
    ) {
        types.forEach { type ->
            Surface(
                color = MaterialTheme.colorScheme.secondaryContainer,
                shape = MaterialTheme.shapes.small,
            ) {
                val label = pokemonTypeLabels[type]
                Text(
                    text = label?.let { stringResource(it) } ?: type.replaceFirstChar { it.titlecase() },
                    modifier = Modifier.padding(horizontal = 8.dp, vertical = 3.dp),
                    style = MaterialTheme.typography.labelSmall,
                )
            }
        }
    }
}

@Composable
private fun Measurement(label: String, value: String, modifier: Modifier) {
    Surface(
        modifier = modifier,
        color = MaterialTheme.colorScheme.surfaceContainer,
        shape = MaterialTheme.shapes.medium,
    ) {
        Column(modifier = Modifier.padding(12.dp)) {
            Text(label, style = MaterialTheme.typography.labelMedium)
            Text(value, style = MaterialTheme.typography.titleMedium)
        }
    }
}
