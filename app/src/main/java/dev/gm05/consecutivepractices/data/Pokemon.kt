package dev.gm05.consecutivepractices.data

import androidx.annotation.DrawableRes

data class Pokemon(
    val id: Int,
    val name: String,
    @DrawableRes val sprite: Int,
    val types: List<PokemonType>,
    val heightDm: Int,
    val weightHg: Int,
    val stats: PokemonStats,
    val evolution: List<String>,
)

enum class PokemonType {
    GRASS, POISON, FIRE, FLYING, WATER, BUG, NORMAL, ELECTRIC
}

data class PokemonStats(
    val hp: Int,
    val attack: Int,
    val defense: Int,
    val specialAttack: Int,
    val specialDefense: Int,
    val speed: Int,
)
