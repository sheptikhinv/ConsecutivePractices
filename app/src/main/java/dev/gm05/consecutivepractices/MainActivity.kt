package dev.gm05.consecutivepractices

import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.activity.viewModels
import androidx.lifecycle.createSavedStateHandle
import androidx.lifecycle.viewmodel.initializer
import androidx.lifecycle.viewmodel.viewModelFactory
import dev.gm05.consecutivepractices.domain.GetPokemon
import dev.gm05.consecutivepractices.domain.GetPokemonPage
import dev.gm05.consecutivepractices.ui.PokedexApp
import dev.gm05.consecutivepractices.ui.PokemonViewModel
import dev.gm05.consecutivepractices.ui.TrainerProfileViewModel
import dev.gm05.consecutivepractices.ui.theme.ConsecutivePracticesTheme

class MainActivity : ComponentActivity() {
    private val trainerProfileViewModel: TrainerProfileViewModel by viewModels {
        viewModelFactory {
            initializer {
                val pokedex = application as PokedexApplication
                TrainerProfileViewModel(
                    pokedex.trainerProfileStorage,
                    pokedex.trainerPortfolioDownloader,
                    pokedex.trainerReminder,
                    createSavedStateHandle(),
                )
            }
        }
    }

    private val viewModel: PokemonViewModel by viewModels {
        viewModelFactory {
            initializer {
                val pokedex = application as PokedexApplication
                val repository = pokedex.pokemonRepository
                PokemonViewModel(
                    GetPokemonPage(repository),
                    GetPokemon(repository),
                    pokedex.filterStorage,
                    pokedex.filterCache,
                    pokedex.favoriteStorage,
                )
            }
        }
    }

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        enableEdgeToEdge()
        setContent {
            ConsecutivePracticesTheme {
                PokedexApp(viewModel, trainerProfileViewModel)
            }
        }
    }
}
