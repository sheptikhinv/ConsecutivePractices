package dev.gm05.consecutivepractices.data

import io.ktor.client.HttpClient
import io.ktor.client.call.body
import io.ktor.client.request.get
import io.ktor.client.request.header
import io.ktor.client.request.parameter
import io.ktor.http.HttpHeaders

internal class PokeApi(private val client: HttpClient) {
    suspend fun getPage(limit: Int, offset: Int, refresh: Boolean): PokemonPageDto =
        client.get("pokemon/") {
            parameter("limit", limit)
            parameter("offset", offset)
            if (refresh) header(HttpHeaders.CacheControl, "max-age=0")
        }.body()

    suspend fun getPokemon(id: Int): PokemonDto = getPokemon("pokemon/$id/")

    suspend fun getPokemon(url: String, refresh: Boolean = false): PokemonDto =
        client.get(url) {
            if (refresh) header(HttpHeaders.CacheControl, "max-age=0")
        }.body()

    suspend fun getSpecies(name: String): PokemonSpeciesDto =
        client.get("pokemon-species/$name/").body()

    suspend fun getEvolution(url: String): EvolutionChainDto = client.get(url).body()
}
