package dev.gm05.consecutivepractices.ui

import androidx.annotation.DrawableRes
import androidx.annotation.StringRes
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.padding
import androidx.compose.material3.Badge
import androidx.compose.material3.BadgedBox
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
import androidx.compose.runtime.key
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
private const val FILTERS = "filters"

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
internal fun PokedexApp(viewModel: PokemonViewModel) {
    val navController = rememberNavController()
    val entry by navController.currentBackStackEntryAsState()
    val catalog by viewModel.catalog.collectAsStateWithLifecycle()
    val details by viewModel.details.collectAsStateWithLifecycle()
    val filters by viewModel.filters.collectAsStateWithLifecycle()
    val favorites by viewModel.favorites.collectAsStateWithLifecycle()
    val snackbarHost = remember { SnackbarHostState() }
    val refreshError = stringResource(R.string.pokemon_refresh_error)
    val favoriteError = stringResource(R.string.favorite_save_error)
    val currentRoute = entry?.destination?.route
    val currentTab = PokedexTab.entries.firstOrNull { it.route == currentRoute }
    val showDetails = currentRoute == DETAILS
    val showFilters = currentRoute == FILTERS
    val pokemonId = entry?.arguments?.getInt(POKEMON_ID)
    val detailState = details?.takeIf { it.id == pokemonId }?.state
    val loadedDetails = detailState as? DetailsState.Loaded
    val loadedFavorites = favorites as? FavoritesState.Loaded
    val favorite = loadedFavorites?.entries?.firstOrNull { it.pokemon.summary.id == pokemonId }
    val title = when {
        showFilters -> stringResource(R.string.catalog_filters)
        showDetails -> loadedDetails?.pokemon?.summary?.name
                ?: favorite?.pokemon?.summary?.name
                ?: catalog.pokemon.firstOrNull { it.id == pokemonId }?.name
                ?: stringResource(R.string.pokemon_details)
        else -> stringResource((currentTab ?: PokedexTab.CATALOG).title)
    }

    fun openPokemon(id: Int) {
        navController.navigate("pokemon/$id") { launchSingleTop = true }
    }

    LaunchedEffect(catalog.refreshFailed, refreshError) {
        if (catalog.refreshFailed) {
            snackbarHost.showSnackbar(refreshError)
            viewModel.dismissRefreshError()
        }
    }
    LaunchedEffect(viewModel, favoriteError) {
        viewModel.favoriteErrors.collect { snackbarHost.showSnackbar(favoriteError) }
    }

    Scaffold(
        snackbarHost = { SnackbarHost(snackbarHost) },
        topBar = {
            TopAppBar(
                title = { Text(title) },
                navigationIcon = {
                    if (showDetails || showFilters) {
                        IconButton(onClick = { navController.popBackStack() }) {
                            Icon(
                                painter = painterResource(R.drawable.ic_back),
                                contentDescription = stringResource(R.string.back),
                            )
                        }
                    }
                },
                actions = {
                    if (currentTab == PokedexTab.CATALOG) {
                        IconButton(onClick = {
                            navController.navigate(FILTERS) { launchSingleTop = true }
                        }) {
                            BadgedBox(badge = { if (filters.isActive) Badge() }) {
                                Icon(
                                    painter = painterResource(R.drawable.ic_filter),
                                    contentDescription = stringResource(
                                        if (filters.isActive) R.string.catalog_filters_active else R.string.catalog_filters,
                                    ),
                                )
                            }
                        }
                    }
                    if (showDetails && loadedDetails != null && loadedFavorites != null) {
                        val isFavorite = favorite != null
                        IconButton(
                            onClick = { viewModel.toggleFavorite(loadedDetails) },
                            enabled = !loadedFavorites.updating,
                        ) {
                            Icon(
                                painter = painterResource(
                                    if (isFavorite) R.drawable.ic_favorite else R.drawable.ic_favorite_outline,
                                ),
                                contentDescription = stringResource(
                                    if (isFavorite) R.string.favorite_remove else R.string.favorite_add,
                                ),
                            )
                        }
                    }
                },
            )
        },
        bottomBar = {
            if (!showDetails && !showFilters) {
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
                key(filters) {
                    PokemonList(
                        state = catalog,
                        filtered = filters.isActive,
                        onLoadNextPage = viewModel::loadNextPage,
                        onRefresh = viewModel::refreshCatalog,
                        onPokemonClick = ::openPokemon,
                    )
                }
            }
            composable(PokedexTab.FAVORITES.route) {
                FavoritePokemonList(favorites, viewModel::loadFavorites, ::openPokemon)
            }
            composable(PokedexTab.PROFILE.route) {
                Placeholder(R.string.profile_placeholder)
            }
            composable(FILTERS) {
                CatalogFilterScreen(filters) { applied ->
                    viewModel.applyFilters(applied)
                    navController.popBackStack()
                }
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
                    is DetailsState.Loaded -> {
                        val sprite = favorite?.sprite ?: state.savedSprite ?: state.pokemon.summary.spriteUrl
                        PokemonDetails(state.pokemon, sprite)
                    }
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
