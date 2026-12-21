package dev.gm05.consecutivepractices.ui

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import dev.gm05.consecutivepractices.data.CatalogFilterCache
import dev.gm05.consecutivepractices.data.CatalogFilterStorage
import dev.gm05.consecutivepractices.data.FavoritePokemon
import dev.gm05.consecutivepractices.data.FavoritePokemonStorage
import dev.gm05.consecutivepractices.domain.CatalogFilters
import dev.gm05.consecutivepractices.domain.GetPokemon
import dev.gm05.consecutivepractices.domain.GetPokemonPage
import dev.gm05.consecutivepractices.domain.Pokemon
import dev.gm05.consecutivepractices.domain.PokemonSummary
import dev.gm05.consecutivepractices.domain.pokemonSlug
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.Job
import kotlinx.coroutines.channels.Channel
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.flow.receiveAsFlow
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch

data class CatalogState(
    val pokemon: List<PokemonSummary> = emptyList(),
    val nextOffset: Int? = 0,
    val isLoading: Boolean = false,
    val hasError: Boolean = false,
    val isRefreshing: Boolean = false,
    val refreshFailed: Boolean = false,
)

sealed interface DetailsState {
    data object Loading : DetailsState
    data object Error : DetailsState
    data class Loaded(val pokemon: Pokemon, val savedSprite: ByteArray? = null) : DetailsState
}

internal sealed interface FavoritesState {
    data object Loading : FavoritesState
    data object Error : FavoritesState
    data class Loaded(val entries: List<FavoritePokemon>, val updating: Boolean = false) : FavoritesState
}

internal class PokemonViewModel(
    private val getPokemonPage: GetPokemonPage,
    private val getPokemon: GetPokemon,
    private val filterStorage: CatalogFilterStorage,
    private val filterCache: CatalogFilterCache,
    private val favoriteStorage: FavoritePokemonStorage,
) : ViewModel() {
    private val _catalog = MutableStateFlow(CatalogState())
    val catalog = _catalog.asStateFlow()
    val filters = filterCache.filters
    private var catalogJob: Job? = null

    private val _details = MutableStateFlow<Map<String, DetailsState>>(emptyMap())
    val details = _details.asStateFlow()
    private var detailsJob: Job? = null

    private val _favorites = MutableStateFlow<FavoritesState>(FavoritesState.Loading)
    val favorites = _favorites.asStateFlow()
    private var favoritesLoadJob: Job? = null
    private val _favoriteErrors = Channel<Unit>(Channel.CONFLATED)
    val favoriteErrors = _favoriteErrors.receiveAsFlow()

    init {
        loadNextPage()
        loadFavorites()
    }

    fun applyFilters(draft: CatalogFilters) {
        val applied = draft.copy(query = draft.query.trim())
        filterStorage.save(applied)
        filterCache.update(applied)
        catalogJob?.cancel()
        _catalog.value = CatalogState()
        loadNextPage()
    }

    fun loadNextPage() {
        val offset = _catalog.value.nextOffset ?: return
        loadPage(offset, refresh = false)
    }

    fun refreshCatalog() = loadPage(offset = 0, refresh = true)

    fun dismissRefreshError() {
        _catalog.update { it.copy(refreshFailed = false) }
    }

    private fun loadPage(offset: Int, refresh: Boolean) {
        val current = _catalog.value
        if (current.isLoading || current.isRefreshing) return
        _catalog.value = current.copy(
            isLoading = !refresh,
            hasError = false,
            isRefreshing = refresh,
            refreshFailed = false,
        )

        val applied = filters.value
        catalogJob = viewModelScope.launch {
            try {
                val page = getPokemonPage(offset, refresh, applied)
                val entries = if (refresh) page.entries else current.pokemon + page.entries
                _catalog.value = CatalogState(entries, page.nextOffset)
            } catch (error: CancellationException) {
                throw error
            } catch (_: Exception) {
                _catalog.value = if (refresh && current.pokemon.isNotEmpty()) {
                    current.copy(refreshFailed = true)
                } else {
                    current.copy(hasError = true)
                }
            }
        }
    }

    fun selectPokemon(key: String) {
        if (_details.value[key] !is DetailsState.Loaded) loadPokemon(key)
    }

    fun loadPokemon(key: String) {
        detailsJob?.cancel()
        _details.update { it + (key to DetailsState.Loading) }

        detailsJob = viewModelScope.launch {
            val state = try {
                val favorites = _favorites.first { it != FavoritesState.Loading } as? FavoritesState.Loaded
                val id = key.toIntOrNull()
                val saved = favorites?.entries?.firstOrNull { (pokemon) ->
                    if (id != null) {
                        pokemon.summary.id == id
                    } else {
                        (pokemon.isDefaultForm && pokemon.species == key) || pokemon.summary.name.pokemonSlug() == key
                    }
                }
                if (saved == null) DetailsState.Loaded(getPokemon(key))
                else DetailsState.Loaded(saved.pokemon, saved.sprite)
            } catch (error: CancellationException) {
                throw error
            } catch (_: Exception) {
                DetailsState.Error
            }
            _details.update { it + (key to state) }
        }
    }

    fun loadFavorites() {
        if (favoritesLoadJob?.isActive == true) return
        _favorites.value = FavoritesState.Loading
        favoritesLoadJob = viewModelScope.launch {
            _favorites.value = try {
                FavoritesState.Loaded(favoriteStorage.getAll())
            } catch (error: CancellationException) {
                throw error
            } catch (_: Exception) {
                FavoritesState.Error
            }
        }
    }

    fun toggleFavorite(details: DetailsState.Loaded) {
        val current = _favorites.value as? FavoritesState.Loaded ?: return
        if (current.updating) return
        _favorites.value = current.copy(updating = true)

        viewModelScope.launch {
            val id = details.pokemon.summary.id
            _favorites.value = try {
                val existing = current.entries.firstOrNull { it.pokemon.summary.id == id }
                val updated = if (existing == null) {
                    val saved = favoriteStorage.add(details.pokemon, details.savedSprite)
                    (current.entries + saved).sortedBy { it.pokemon.summary.id }
                } else {
                    favoriteStorage.remove(id)
                    current.entries - existing
                }
                FavoritesState.Loaded(updated)
            } catch (error: CancellationException) {
                throw error
            } catch (_: Exception) {
                _favoriteErrors.trySend(Unit)
                current
            }
        }
    }
}
