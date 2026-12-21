package dev.gm05.consecutivepractices

import android.app.Application
import com.chuckerteam.chucker.api.ChuckerInterceptor
import dev.gm05.consecutivepractices.data.NetworkPokemonRepository
import dev.gm05.consecutivepractices.data.PokeApi
import dev.gm05.consecutivepractices.domain.PokemonRepository
import io.ktor.client.HttpClient
import io.ktor.client.engine.okhttp.OkHttp
import io.ktor.client.plugins.HttpTimeout
import io.ktor.client.plugins.contentnegotiation.ContentNegotiation
import io.ktor.client.plugins.defaultRequest
import io.ktor.serialization.gson.gson

class PokedexApplication : Application() {
    val pokemonRepository: PokemonRepository by lazy {
        val client = HttpClient(OkHttp) {
            expectSuccess = true
            defaultRequest { url("https://pokeapi.co/api/v2/") }
            install(ContentNegotiation) { gson() }
            install(HttpTimeout) {
                connectTimeoutMillis = 10_000
                requestTimeoutMillis = 20_000
            }
            engine {
                addInterceptor(
                    ChuckerInterceptor.Builder(this@PokedexApplication)
                        .alwaysReadResponseBody(true)
                        .build(),
                )
            }
        }
        NetworkPokemonRepository(PokeApi(client))
    }
}
