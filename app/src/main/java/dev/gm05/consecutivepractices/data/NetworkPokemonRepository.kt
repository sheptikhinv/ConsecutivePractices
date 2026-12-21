package dev.gm05.consecutivepractices.data

import dev.gm05.consecutivepractices.domain.CatalogFilters
import dev.gm05.consecutivepractices.domain.EvolutionStage
import dev.gm05.consecutivepractices.domain.Pokemon
import dev.gm05.consecutivepractices.domain.PokemonPage
import dev.gm05.consecutivepractices.domain.PokemonRepository
import dev.gm05.consecutivepractices.domain.PokemonStats
import dev.gm05.consecutivepractices.domain.PokemonSummary
import dev.gm05.consecutivepractices.domain.pokemonDisplayName
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.async
import kotlinx.coroutines.awaitAll
import kotlinx.coroutines.coroutineScope
import kotlinx.coroutines.withContext

private const val INDEX_PAGE_SIZE = 2000
private const val ALTERNATE_FORM_START = 10000
private const val SPRITE_DIRECTORY = "https://raw.githubusercontent.com/PokeAPI/sprites/master/sprites/pokemon"
private val nameSeparator = Regex("[\\s-]+")

internal class NetworkPokemonRepository(private val api: PokeApi) : PokemonRepository {
    override suspend fun getPage(
        limit: Int,
        offset: Int,
        refresh: Boolean,
        filters: CatalogFilters,
    ): PokemonPage = withContext(Dispatchers.IO) {
        if (filters.isActive) {
            getFilteredPage(limit, offset, refresh, filters)
        } else {
            val page = api.getPage(limit, offset, refresh)
            // The list endpoint only returns names and links, so load each entry's sprite and types.
            val entries = page.results.map { result ->
                async { api.getPokemon(result.url, refresh).toSummary() }
            }.awaitAll()
            val nextOffset = if (page.next != null) offset + entries.size else null
            PokemonPage(entries, nextOffset)
        }
    }

    private suspend fun getFilteredPage(
        limit: Int,
        offset: Int,
        refresh: Boolean,
        filters: CatalogFilters,
    ): PokemonPage = coroutineScope {
        val generation = async {
            filters.generation?.let { id ->
                api.getGeneration(id, refresh).species.mapTo(mutableSetOf()) { it.id }
            }
        }
        val index = if (filters.type == null) {
            loadIndex(refresh)
        } else {
            api.getType(filters.type, refresh).pokemon.map { it.pokemon }.sortedBy { it.id }
        }
        val species = generation.await()
        val query = filters.query.trim()
        val number = query.removePrefix("№").removePrefix("#").trim().toIntOrNull()
        val name = query.replace(nameSeparator, "-")
        val candidates = index.filter { entry ->
            val matchesQuery = if (number == null) {
                entry.name.contains(name, ignoreCase = true)
            } else {
                entry.id == number
            }
            // National Pokédex entries share their species ID. Alternate forms have their own IDs.
            matchesQuery && (species == null || entry.id in species || entry.id >= ALTERNATE_FORM_START)
        }

        val entries = mutableListOf<PokemonSummary>()
        var next = offset
        while (next < candidates.size && entries.size < limit) {
            val end = (next + limit - entries.size).coerceAtMost(candidates.size)
            val pokemon = candidates.subList(next, end).map { entry ->
                async { api.getPokemon(entry.url, refresh) }
            }.awaitAll()
            pokemon.filter { species == null || it.species.id in species }
                .mapTo(entries) { it.toSummary() }
            next = end
        }
        PokemonPage(entries, next.takeIf { it < candidates.size })
    }

    private suspend fun loadIndex(refresh: Boolean): List<NamedResourceDto> = buildList {
        do {
            val page = api.getPage(INDEX_PAGE_SIZE, size, refresh)
            addAll(page.results)
        } while (page.next != null && page.results.isNotEmpty())
    }

    override suspend fun getPokemon(key: String): Pokemon = withContext(Dispatchers.IO) {
        val id = key.toIntOrNull()
        val (pokemon, species) = if (id == null) {
            val species = api.getSpecies(key)
            val defaultForm = species.varieties.first { it.isDefault }
            api.getPokemon(defaultForm.pokemon.url) to species
        } else {
            val pokemon = api.getPokemon(id)
            pokemon to api.getSpecies(pokemon.species.name)
        }
        val evolution = species.evolutionChain?.let { api.getEvolution(it.url).chain.toStage() }
        val stats = pokemon.stats.associate { it.stat.name to it.baseStat }

        Pokemon(
            summary = pokemon.toSummary(),
            heightDm = pokemon.height,
            weightHg = pokemon.weight,
            stats = PokemonStats(
                hp = stats.getValue("hp"),
                attack = stats.getValue("attack"),
                defense = stats.getValue("defense"),
                specialAttack = stats.getValue("special-attack"),
                specialDefense = stats.getValue("special-defense"),
                speed = stats.getValue("speed"),
            ),
            species = pokemon.species.name,
            isDefaultForm = pokemon.isDefault,
            evolution = evolution,
        )
    }

    private fun PokemonDto.toSummary() = PokemonSummary(
        id = id,
        name = name.pokemonDisplayName(),
        spriteUrl = sprites.frontDefault,
        types = types.sortedBy { it.slot }.map { it.type.name },
    )

    private fun EvolutionLinkDto.toStage(): EvolutionStage = EvolutionStage(
        species = species.name,
        spriteUrl = "$SPRITE_DIRECTORY/${species.id}.png",
        evolvesTo = evolvesTo.map { it.toStage() },
    )
}
