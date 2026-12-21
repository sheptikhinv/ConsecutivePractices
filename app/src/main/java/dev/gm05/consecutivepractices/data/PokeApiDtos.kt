package dev.gm05.consecutivepractices.data

import com.google.gson.annotations.SerializedName

internal data class PokemonPageDto(
    val next: String?,
    val results: List<NamedResourceDto>,
)

internal data class NamedResourceDto(val name: String, val url: String) {
    val id: Int
        get() = url.trimEnd('/').substringAfterLast('/').toInt()
}

internal data class TypeDto(val pokemon: List<TypePokemonDto>)

internal data class TypePokemonDto(val pokemon: NamedResourceDto)

internal data class GenerationDto(
    @SerializedName("pokemon_species") val species: List<NamedResourceDto>,
)

internal data class PokemonDto(
    val id: Int,
    val name: String,
    val height: Int,
    val weight: Int,
    val sprites: SpritesDto,
    val types: List<PokemonTypeDto>,
    val stats: List<PokemonStatDto>,
    val species: NamedResourceDto,
)

internal data class SpritesDto(@SerializedName("front_default") val frontDefault: String?)

internal data class PokemonTypeDto(val slot: Int, val type: NamedResourceDto)

internal data class PokemonStatDto(
    @SerializedName("base_stat") val baseStat: Int,
    val stat: NamedResourceDto,
)

internal data class PokemonSpeciesDto(
    @SerializedName("evolution_chain") val evolutionChain: ResourceDto?,
)

internal data class ResourceDto(val url: String)

internal data class EvolutionChainDto(val chain: EvolutionLinkDto)

internal data class EvolutionLinkDto(
    val species: NamedResourceDto,
    @SerializedName("evolves_to") val evolvesTo: List<EvolutionLinkDto>,
)
