package dev.gm05.consecutivepractices

import android.app.Application
import com.chuckerteam.chucker.api.ChuckerInterceptor
import dev.gm05.consecutivepractices.data.CatalogFilterCache
import dev.gm05.consecutivepractices.data.CatalogFilterStorage
import dev.gm05.consecutivepractices.data.FavoritePokemonStorage
import dev.gm05.consecutivepractices.data.NetworkPokemonRepository
import dev.gm05.consecutivepractices.data.PokeApi
import dev.gm05.consecutivepractices.data.TrainerPortfolioDownloader
import dev.gm05.consecutivepractices.data.TrainerProfileStorage
import dev.gm05.consecutivepractices.data.TrainerReminder
import dev.gm05.consecutivepractices.domain.PokemonRepository
import io.ktor.client.HttpClient
import io.ktor.client.engine.okhttp.OkHttp
import io.ktor.client.plugins.HttpTimeout
import io.ktor.client.plugins.contentnegotiation.ContentNegotiation
import io.ktor.client.plugins.defaultRequest
import io.ktor.serialization.gson.gson
import java.io.File
import okhttp3.Cache

private const val POKEAPI_CACHE_SIZE = 32L * 1024 * 1024

class PokedexApplication : Application() {
    internal val filterStorage by lazy { CatalogFilterStorage(getSharedPreferences("catalog", MODE_PRIVATE)) }
    internal val filterCache by lazy { CatalogFilterCache(filterStorage.read()) }
    internal val favoriteStorage by lazy { FavoritePokemonStorage(this, pokeApi) }
    internal val trainerProfileStorage by lazy { TrainerProfileStorage(this) }
    internal val trainerPortfolioDownloader by lazy { TrainerPortfolioDownloader(this) }
    internal val trainerReminder by lazy { TrainerReminder(this) }
    val pokemonRepository: PokemonRepository by lazy { NetworkPokemonRepository(pokeApi) }

    private val pokeApi by lazy {
        val apiCache = Cache(File(cacheDir, "pokeapi"), POKEAPI_CACHE_SIZE)
        val client = HttpClient(OkHttp) {
            expectSuccess = true
            defaultRequest { url("https://pokeapi.co/api/v2/") }
            install(ContentNegotiation) { gson() }
            install(HttpTimeout) {
                connectTimeoutMillis = 10_000
                requestTimeoutMillis = 20_000
            }
            engine {
                config { cache(apiCache) }
                addInterceptor(
                    ChuckerInterceptor.Builder(this@PokedexApplication)
                        .alwaysReadResponseBody(true)
                        .build(),
                )
            }
        }
        PokeApi(client)
    }
}
