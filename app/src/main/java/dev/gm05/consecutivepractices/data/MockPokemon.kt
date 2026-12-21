package dev.gm05.consecutivepractices.data

import dev.gm05.consecutivepractices.R
import dev.gm05.consecutivepractices.data.PokemonType.BUG
import dev.gm05.consecutivepractices.data.PokemonType.ELECTRIC
import dev.gm05.consecutivepractices.data.PokemonType.FIRE
import dev.gm05.consecutivepractices.data.PokemonType.FLYING
import dev.gm05.consecutivepractices.data.PokemonType.GRASS
import dev.gm05.consecutivepractices.data.PokemonType.NORMAL
import dev.gm05.consecutivepractices.data.PokemonType.POISON
import dev.gm05.consecutivepractices.data.PokemonType.WATER

private val bulbasaurEvolution = listOf("Bulbasaur", "Ivysaur", "Venusaur")
private val charmanderEvolution = listOf("Charmander", "Charmeleon", "Charizard")
private val squirtleEvolution = listOf("Squirtle", "Wartortle", "Blastoise")
private val caterpieEvolution = listOf("Caterpie", "Metapod", "Butterfree")
private val pidgeyEvolution = listOf("Pidgey", "Pidgeotto", "Pidgeot")
private val pichuEvolution = listOf("Pichu", "Pikachu", "Raichu")

// Local sample records from PokéAPI. Sprites: https://github.com/PokeAPI/sprites
internal val mockPokemon = listOf(
    Pokemon(
        1, "Bulbasaur", R.drawable.pokemon_1, listOf(GRASS, POISON),
        7, 69, PokemonStats(45, 49, 49, 65, 65, 45), bulbasaurEvolution,
    ),
    Pokemon(
        2, "Ivysaur", R.drawable.pokemon_2, listOf(GRASS, POISON),
        10, 130, PokemonStats(60, 62, 63, 80, 80, 60), bulbasaurEvolution,
    ),
    Pokemon(
        3, "Venusaur", R.drawable.pokemon_3, listOf(GRASS, POISON),
        20, 1000, PokemonStats(80, 82, 83, 100, 100, 80), bulbasaurEvolution,
    ),
    Pokemon(
        4, "Charmander", R.drawable.pokemon_4, listOf(FIRE),
        6, 85, PokemonStats(39, 52, 43, 60, 50, 65), charmanderEvolution,
    ),
    Pokemon(
        5, "Charmeleon", R.drawable.pokemon_5, listOf(FIRE),
        11, 190, PokemonStats(58, 64, 58, 80, 65, 80), charmanderEvolution,
    ),
    Pokemon(
        6, "Charizard", R.drawable.pokemon_6, listOf(FIRE, FLYING),
        17, 905, PokemonStats(78, 84, 78, 109, 85, 100), charmanderEvolution,
    ),
    Pokemon(
        7, "Squirtle", R.drawable.pokemon_7, listOf(WATER),
        5, 90, PokemonStats(44, 48, 65, 50, 64, 43), squirtleEvolution,
    ),
    Pokemon(
        8, "Wartortle", R.drawable.pokemon_8, listOf(WATER),
        10, 225, PokemonStats(59, 63, 80, 65, 80, 58), squirtleEvolution,
    ),
    Pokemon(
        9, "Blastoise", R.drawable.pokemon_9, listOf(WATER),
        16, 855, PokemonStats(79, 83, 100, 85, 105, 78), squirtleEvolution,
    ),
    Pokemon(
        10, "Caterpie", R.drawable.pokemon_10, listOf(BUG),
        3, 29, PokemonStats(45, 30, 35, 20, 20, 45), caterpieEvolution,
    ),
    Pokemon(
        11, "Metapod", R.drawable.pokemon_11, listOf(BUG),
        7, 99, PokemonStats(50, 20, 55, 25, 25, 30), caterpieEvolution,
    ),
    Pokemon(
        12, "Butterfree", R.drawable.pokemon_12, listOf(BUG, FLYING),
        11, 320, PokemonStats(60, 45, 50, 90, 80, 70), caterpieEvolution,
    ),
    Pokemon(
        16, "Pidgey", R.drawable.pokemon_16, listOf(NORMAL, FLYING),
        3, 18, PokemonStats(40, 45, 40, 35, 35, 56), pidgeyEvolution,
    ),
    Pokemon(
        17, "Pidgeotto", R.drawable.pokemon_17, listOf(NORMAL, FLYING),
        11, 300, PokemonStats(63, 60, 55, 50, 50, 71), pidgeyEvolution,
    ),
    Pokemon(
        18, "Pidgeot", R.drawable.pokemon_18, listOf(NORMAL, FLYING),
        15, 395, PokemonStats(83, 80, 75, 70, 70, 101), pidgeyEvolution,
    ),
    Pokemon(
        25, "Pikachu", R.drawable.pokemon_25, listOf(ELECTRIC),
        4, 60, PokemonStats(35, 55, 40, 50, 50, 90), pichuEvolution,
    ),
    Pokemon(
        26, "Raichu", R.drawable.pokemon_26, listOf(ELECTRIC),
        8, 300, PokemonStats(60, 90, 55, 90, 80, 110), pichuEvolution,
    ),
    Pokemon(
        172, "Pichu", R.drawable.pokemon_172, listOf(ELECTRIC),
        3, 20, PokemonStats(20, 40, 15, 35, 35, 60), pichuEvolution,
    ),
)
