package dev.gm05.consecutivepractices.ui

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import dev.gm05.consecutivepractices.domain.GetPokemon
import dev.gm05.consecutivepractices.domain.GetPokemonPage
import dev.gm05.consecutivepractices.domain.Pokemon
import dev.gm05.consecutivepractices.domain.PokemonSummary
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.Job
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.launch

data class CatalogState(
    val pokemon: List<PokemonSummary> = emptyList(),
    val nextOffset: Int? = 0,
    val isLoading: Boolean = false,
    val hasError: Boolean = false,
)

sealed interface DetailsState {
    data object Loading : DetailsState
    data object Error : DetailsState
    data class Loaded(val pokemon: Pokemon) : DetailsState
}

data class PokemonDetailsRequest(val id: Int, val state: DetailsState)

class PokemonViewModel(
    private val getPokemonPage: GetPokemonPage,
    private val getPokemon: GetPokemon,
) : ViewModel() {
    private val _catalog = MutableStateFlow(CatalogState())
    val catalog = _catalog.asStateFlow()

    private val _details = MutableStateFlow<PokemonDetailsRequest?>(null)
    val details = _details.asStateFlow()
    private var detailsJob: Job? = null

    init {
        loadNextPage()
    }

    fun loadNextPage() {
        val current = _catalog.value
        val offset = current.nextOffset ?: return
        if (current.isLoading) return
        _catalog.value = current.copy(isLoading = true, hasError = false)

        viewModelScope.launch {
            try {
                val page = getPokemonPage(offset)
                _catalog.value = CatalogState(current.pokemon + page.entries, page.nextOffset)
            } catch (error: CancellationException) {
                throw error
            } catch (_: Exception) {
                _catalog.value = current.copy(hasError = true)
            }
        }
    }

    fun selectPokemon(id: Int) {
        if (_details.value?.id != id) loadPokemon(id)
    }

    fun loadPokemon(id: Int) {
        detailsJob?.cancel()
        _details.value = PokemonDetailsRequest(id, DetailsState.Loading)

        detailsJob = viewModelScope.launch {
            val state = try {
                DetailsState.Loaded(getPokemon(id))
            } catch (error: CancellationException) {
                throw error
            } catch (_: Exception) {
                DetailsState.Error
            }
            _details.value = PokemonDetailsRequest(id, state)
        }
    }
}
