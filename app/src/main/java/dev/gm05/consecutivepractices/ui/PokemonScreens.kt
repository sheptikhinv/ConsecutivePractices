package dev.gm05.consecutivepractices.ui

import androidx.compose.foundation.Image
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
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import dev.gm05.consecutivepractices.R
import dev.gm05.consecutivepractices.data.Pokemon
import dev.gm05.consecutivepractices.data.PokemonType

@Composable
internal fun PokemonList(pokemon: List<Pokemon>, onPokemonClick: (Int) -> Unit) {
    LazyColumn(
        modifier = Modifier.fillMaxSize(),
        contentPadding = PaddingValues(start = 16.dp, end = 16.dp, top = 8.dp, bottom = 16.dp),
        verticalArrangement = Arrangement.spacedBy(8.dp),
    ) {
        items(pokemon, key = { it.id }) { item ->
            Card(
                onClick = { onPokemonClick(item.id) },
                colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surfaceContainer),
            ) {
                Row(
                    modifier = Modifier.fillMaxWidth().padding(end = 16.dp),
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    PokemonSprite(item, Modifier.size(80.dp))
                    Column(
                        modifier = Modifier.weight(1f).padding(vertical = 8.dp),
                        verticalArrangement = Arrangement.spacedBy(4.dp),
                    ) {
                        Text(item.name, style = MaterialTheme.typography.titleMedium)
                        PokemonTypes(item.types)
                    }
                    PokemonNumber(item.id)
                }
            }
        }
    }
}

@Composable
internal fun PokemonDetails(pokemon: Pokemon) {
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
                    PokemonSprite(pokemon, Modifier.size(176.dp))
                    Box(modifier = Modifier.align(Alignment.TopEnd).padding(16.dp)) {
                        PokemonNumber(pokemon.id)
                    }
                }
            }
        }
        item { PokemonTypes(pokemon.types) }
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
        item {
            Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                Text(stringResource(R.string.evolution), style = MaterialTheme.typography.titleMedium)
                FlowRow(
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                    verticalArrangement = Arrangement.spacedBy(4.dp),
                ) {
                    pokemon.evolution.forEachIndexed { index, stage ->
                        Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                            if (index > 0) Text("→")
                            Text(
                                text = stage,
                                fontWeight = if (stage == pokemon.name) FontWeight.Bold else FontWeight.Normal,
                            )
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun PokemonSprite(pokemon: Pokemon, modifier: Modifier) {
    Image(
        painter = painterResource(pokemon.sprite),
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

@Composable
private fun PokemonTypes(types: List<PokemonType>) {
    FlowRow(
        horizontalArrangement = Arrangement.spacedBy(4.dp),
        verticalArrangement = Arrangement.spacedBy(4.dp),
    ) {
        types.forEach { type ->
            Surface(
                color = MaterialTheme.colorScheme.secondaryContainer,
                shape = MaterialTheme.shapes.small,
            ) {
                val label = when (type) {
                    PokemonType.GRASS -> R.string.type_grass
                    PokemonType.POISON -> R.string.type_poison
                    PokemonType.FIRE -> R.string.type_fire
                    PokemonType.FLYING -> R.string.type_flying
                    PokemonType.WATER -> R.string.type_water
                    PokemonType.BUG -> R.string.type_bug
                    PokemonType.NORMAL -> R.string.type_normal
                    PokemonType.ELECTRIC -> R.string.type_electric
                }
                Text(
                    text = stringResource(label),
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
