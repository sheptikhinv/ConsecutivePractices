package dev.gm05.consecutivepractices.domain

interface PokemonRepository {
    suspend fun getPage(limit: Int, offset: Int): PokemonPage
    suspend fun getPokemon(id: Int): Pokemon
}
