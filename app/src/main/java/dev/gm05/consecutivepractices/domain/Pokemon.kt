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
    val evolutionPaths: List<List<String>>,
)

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
