package dev.gm05.consecutivepractices.domain

data class PokemonSummary(
    val id: Int,
    val name: String,
    val spriteUrl: String?,
    val types: List<String>,
)

data class Pokemon(
    val summary: PokemonSummary,
    val heightDm: Int,
    val weightHg: Int,
    val stats: PokemonStats,
    val species: String? = null,
    val isDefaultForm: Boolean = false,
    val evolution: EvolutionStage? = null,
)

data class EvolutionStage(
    val species: String,
    val spriteUrl: String?,
    val evolvesTo: List<EvolutionStage>,
) {
    val name: String
        get() = species.pokemonDisplayName()
}

internal fun String.pokemonDisplayName(): String =
    replace('-', ' ').replaceFirstChar { it.titlecase() }

internal fun String.pokemonSlug(): String = lowercase().replace(' ', '-')

data class PokemonStats(
    val hp: Int,
    val attack: Int,
    val defense: Int,
    val specialAttack: Int,
    val specialDefense: Int,
    val speed: Int,
)

data class PokemonPage(
    val entries: List<PokemonSummary>,
    val nextOffset: Int?,
)
