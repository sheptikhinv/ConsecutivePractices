package dev.gm05.consecutivepractices.domain

class GetPokemonPage(private val repository: PokemonRepository) {
    suspend operator fun invoke(offset: Int): PokemonPage = repository.getPage(limit = 20, offset)
}

class GetPokemon(private val repository: PokemonRepository) {
    suspend operator fun invoke(id: Int): Pokemon = repository.getPokemon(id)
}
