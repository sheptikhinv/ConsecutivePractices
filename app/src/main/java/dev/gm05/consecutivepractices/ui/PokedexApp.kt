package dev.gm05.consecutivepractices.ui

import androidx.annotation.DrawableRes
import androidx.annotation.StringRes
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.padding
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.NavigationBar
import androidx.compose.material3.NavigationBarItem
import androidx.compose.material3.Scaffold
import androidx.compose.material3.SnackbarHost
import androidx.compose.material3.SnackbarHostState
import androidx.compose.material3.Text
import androidx.compose.material3.TopAppBar
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.navigation.NavGraph.Companion.findStartDestination
import androidx.navigation.NavType
import androidx.navigation.compose.NavHost
import androidx.navigation.compose.composable
import androidx.navigation.compose.currentBackStackEntryAsState
import androidx.navigation.compose.rememberNavController
import androidx.navigation.navArgument
import dev.gm05.consecutivepractices.R

private const val POKEMON_ID = "pokemonId"
private const val DETAILS = "pokemon/{$POKEMON_ID}"

private enum class PokedexTab(
    val route: String,
    @StringRes val title: Int,
    @DrawableRes val icon: Int,
) {
    CATALOG("catalog", R.string.app_name, R.drawable.ic_catalog),
    FAVORITES("favorites", R.string.tab_favorites, R.drawable.ic_favorite),
    PROFILE("profile", R.string.tab_profile, R.drawable.ic_profile),
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun PokedexApp(viewModel: PokemonViewModel) {
    val navController = rememberNavController()
    val entry by navController.currentBackStackEntryAsState()
    val catalog by viewModel.catalog.collectAsStateWithLifecycle()
    val details by viewModel.details.collectAsStateWithLifecycle()
    val snackbarHost = remember { SnackbarHostState() }
    val refreshError = stringResource(R.string.pokemon_refresh_error)
    val currentRoute = entry?.destination?.route
    val currentTab = PokedexTab.entries.firstOrNull { it.route == currentRoute }
    val showDetails = currentRoute == DETAILS
    val pokemonId = entry?.arguments?.getInt(POKEMON_ID)
    val title = if (showDetails) {
        val loaded = details?.takeIf { it.id == pokemonId }?.state as? DetailsState.Loaded
        loaded?.pokemon?.summary?.name
            ?: catalog.pokemon.firstOrNull { it.id == pokemonId }?.name
            ?: stringResource(R.string.pokemon_details)
    } else {
        stringResource((currentTab ?: PokedexTab.CATALOG).title)
    }

    LaunchedEffect(catalog.refreshFailed, refreshError) {
        if (catalog.refreshFailed) {
            snackbarHost.showSnackbar(refreshError)
            viewModel.dismissRefreshError()
        }
    }

    Scaffold(
        snackbarHost = { SnackbarHost(snackbarHost) },
        topBar = {
            TopAppBar(
                title = { Text(title) },
                navigationIcon = {
                    if (showDetails) {
                        IconButton(onClick = { navController.popBackStack() }) {
                            Icon(
                                painter = painterResource(R.drawable.ic_back),
                                contentDescription = stringResource(R.string.back),
                            )
                        }
                    }
                },
            )
        },
        bottomBar = {
            if (!showDetails) {
                NavigationBar {
                    PokedexTab.entries.forEach { tab ->
                        NavigationBarItem(
                            selected = currentTab == tab,
                            onClick = {
                                navController.navigate(tab.route) {
                                    popUpTo(navController.graph.findStartDestination().id) {
                                        saveState = true
                                    }
                                    launchSingleTop = true
                                    restoreState = true
                                }
                            },
                            icon = { Icon(painterResource(tab.icon), contentDescription = null) },
                            label = { Text(stringResource(tab.title)) },
                        )
                    }
                }
            }
        },
    ) { padding ->
        NavHost(
            navController = navController,
            startDestination = PokedexTab.CATALOG.route,
            modifier = Modifier.padding(padding),
        ) {
            composable(PokedexTab.CATALOG.route) {
                PokemonList(
                    state = catalog,
                    onLoadNextPage = viewModel::loadNextPage,
                    onRefresh = viewModel::refreshCatalog,
                    onPokemonClick = { id ->
                        navController.navigate("pokemon/$id") { launchSingleTop = true }
                    },
                )
            }
            composable(PokedexTab.FAVORITES.route) {
                Placeholder(R.string.favorites_placeholder)
            }
            composable(PokedexTab.PROFILE.route) {
                Placeholder(R.string.profile_placeholder)
            }
            composable(
                route = DETAILS,
                arguments = listOf(navArgument(POKEMON_ID) { type = NavType.IntType }),
            ) { detailEntry ->
                val id = requireNotNull(detailEntry.arguments).getInt(POKEMON_ID)
                LaunchedEffect(id) { viewModel.selectPokemon(id) }
                when (val state = details?.takeIf { it.id == id }?.state) {
                    null, DetailsState.Loading -> LoadingPokemon(Modifier.fillMaxSize())
                    DetailsState.Error -> PokemonLoadError(
                        message = R.string.pokemon_details_error,
                        onRetry = { viewModel.loadPokemon(id) },
                        modifier = Modifier.fillMaxSize(),
                    )
                    is DetailsState.Loaded -> PokemonDetails(state.pokemon)
                }
            }
        }
    }
}

@Composable
private fun Placeholder(@StringRes message: Int) {
    Box(
        modifier = Modifier.fillMaxSize().padding(24.dp),
        contentAlignment = Alignment.Center,
    ) {
        Text(
            text = stringResource(message),
            color = MaterialTheme.colorScheme.onSurfaceVariant,
            textAlign = TextAlign.Center,
        )
    }
}
