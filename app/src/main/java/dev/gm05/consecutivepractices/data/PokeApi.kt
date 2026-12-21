package dev.gm05.consecutivepractices.data

import io.ktor.client.HttpClient
import io.ktor.client.call.body
import io.ktor.client.request.get
import io.ktor.client.request.parameter

internal class PokeApi(private val client: HttpClient) {
    suspend fun getPage(limit: Int, offset: Int): PokemonPageDto =
        client.get("pokemon/") {
            parameter("limit", limit)
            parameter("offset", offset)
        }.body()

    suspend fun getPokemon(id: Int): PokemonDto = getPokemon("pokemon/$id/")

    suspend fun getPokemon(url: String): PokemonDto = client.get(url).body()

    suspend fun getSpecies(name: String): PokemonSpeciesDto =
        client.get("pokemon-species/$name/").body()

    suspend fun getEvolution(url: String): EvolutionChainDto = client.get(url).body()
}
