package dev.gm05.consecutivepractices.ui

import androidx.lifecycle.ViewModel
import dev.gm05.consecutivepractices.data.Pokemon
import dev.gm05.consecutivepractices.data.mockPokemon

class PokemonViewModel : ViewModel() {
    val pokemon: List<Pokemon> = mockPokemon

    fun findPokemon(id: Int): Pokemon? = pokemon.firstOrNull { it.id == id }
}
