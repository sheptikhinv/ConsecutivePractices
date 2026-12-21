package dev.gm05.consecutivepractices.domain

interface PokemonRepository {
    suspend fun getPage(
        limit: Int,
        offset: Int,
        refresh: Boolean,
        filters: CatalogFilters,
    ): PokemonPage
    suspend fun getPokemon(key: String): Pokemon
}
