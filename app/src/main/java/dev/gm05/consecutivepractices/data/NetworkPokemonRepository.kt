package dev.gm05.consecutivepractices.data

import dev.gm05.consecutivepractices.domain.Pokemon
import dev.gm05.consecutivepractices.domain.PokemonPage
import dev.gm05.consecutivepractices.domain.PokemonRepository
import dev.gm05.consecutivepractices.domain.PokemonStats
import dev.gm05.consecutivepractices.domain.PokemonSummary
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.async
import kotlinx.coroutines.awaitAll
import kotlinx.coroutines.withContext

internal class NetworkPokemonRepository(private val api: PokeApi) : PokemonRepository {
    override suspend fun getPage(limit: Int, offset: Int, refresh: Boolean): PokemonPage =
        withContext(Dispatchers.IO) {
            val page = api.getPage(limit, offset, refresh)
            // The list endpoint only returns names and links, so load each entry's sprite and types.
            val entries = page.results.map { result ->
                async { api.getPokemon(result.url, refresh).toSummary() }
            }.awaitAll()
            val nextOffset = if (page.next != null) offset + entries.size else null
            PokemonPage(entries, nextOffset)
        }

    override suspend fun getPokemon(id: Int): Pokemon = withContext(Dispatchers.IO) {
        val pokemon = api.getPokemon(id)
        val species = api.getSpecies(pokemon.species.name)
        val evolution = species.evolutionChain?.let { api.getEvolution(it.url).chain.paths() }.orEmpty()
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
            evolutionPaths = evolution,
        )
    }

    private fun PokemonDto.toSummary() = PokemonSummary(
        id = id,
        name = name.displayName(),
        spriteUrl = sprites.frontDefault,
        types = types.sortedBy { it.slot }.map { it.type.name },
    )

    private fun EvolutionLinkDto.paths(): List<List<String>> {
        val name = species.name.displayName()
        if (evolvesTo.isEmpty()) return listOf(listOf(name))
        return evolvesTo.flatMap { child -> child.paths().map { path -> listOf(name) + path } }
    }

    private fun String.displayName(): String =
        replace('-', ' ').replaceFirstChar { it.titlecase() }
}
