package dev.gm05.consecutivepractices.domain

class GetPokemonPage(private val repository: PokemonRepository) {
    suspend operator fun invoke(offset: Int, refresh: Boolean, filters: CatalogFilters): PokemonPage =
        repository.getPage(limit = 20, offset = offset, refresh = refresh, filters = filters)
}

class GetPokemon(private val repository: PokemonRepository) {
    suspend operator fun invoke(key: String): Pokemon = repository.getPokemon(key)
}
