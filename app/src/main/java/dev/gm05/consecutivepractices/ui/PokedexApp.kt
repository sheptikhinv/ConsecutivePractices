package dev.gm05.consecutivepractices.ui

import android.content.ActivityNotFoundException
import android.content.Intent
import android.net.Uri
import androidx.activity.compose.BackHandler
import androidx.annotation.DrawableRes
import androidx.annotation.StringRes
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.padding
import androidx.compose.material3.Badge
import androidx.compose.material3.BadgedBox
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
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
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalResources
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.res.stringResource
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.navigation.NavBackStackEntry
import androidx.navigation.NavGraph.Companion.findStartDestination
import androidx.navigation.NavType
import androidx.navigation.compose.NavHost
import androidx.navigation.compose.composable
import androidx.navigation.compose.currentBackStackEntryAsState
import androidx.navigation.compose.rememberNavController
import androidx.navigation.navArgument
import dev.gm05.consecutivepractices.R
import dev.gm05.consecutivepractices.domain.pokemonDisplayName
import kotlinx.coroutines.launch

private const val POKEMON_KEY = "pokemonId"
private const val DETAILS = "pokemon/{$POKEMON_KEY}"
private const val FILTERS = "filters"
private const val EDIT_PROFILE = "profile/edit"

private fun NavBackStackEntry.pokemonKey(): String? =
    arguments?.getString(POKEMON_KEY) ?: arguments?.getInt(POKEMON_KEY)?.takeIf { it > 0 }?.toString()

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
internal fun PokedexApp(viewModel: PokemonViewModel, trainerViewModel: TrainerProfileViewModel) {
    val navController = rememberNavController()
    val context = LocalContext.current
    val resources = LocalResources.current
    val entry by navController.currentBackStackEntryAsState()
    val catalog by viewModel.catalog.collectAsStateWithLifecycle()
    val details by viewModel.details.collectAsStateWithLifecycle()
    val filters by viewModel.filters.collectAsStateWithLifecycle()
    val favorites by viewModel.favorites.collectAsStateWithLifecycle()
    val trainerProfile by trainerViewModel.profile.collectAsStateWithLifecycle()
    val profileEditingBusy by trainerViewModel.editingBusy.collectAsStateWithLifecycle()
    val portfolioDownloading by trainerViewModel.downloading.collectAsStateWithLifecycle()
    val snackbarHost = remember { SnackbarHostState() }
    val refreshError = stringResource(R.string.pokemon_refresh_error)
    val favoriteError = stringResource(R.string.favorite_save_error)
    val currentRoute = entry?.destination?.route
    val currentTab = PokedexTab.entries.firstOrNull { it.route == currentRoute }
    val showDetails = currentRoute == DETAILS
    val showFilters = currentRoute == FILTERS
    val showProfileEditor = currentRoute == EDIT_PROFILE
    val pokemonKey = entry?.pokemonKey()
    val loadedDetails = details[pokemonKey] as? DetailsState.Loaded
    val pokemonId = loadedDetails?.pokemon?.summary?.id ?: pokemonKey?.toIntOrNull()
    val loadedFavorites = favorites as? FavoritesState.Loaded
    val favorite = loadedFavorites?.entries?.firstOrNull { it.pokemon.summary.id == pokemonId }
    val title = when {
        showProfileEditor -> stringResource(R.string.trainer_edit)
        showFilters -> stringResource(R.string.catalog_filters)
        showDetails -> loadedDetails?.pokemon?.summary?.name
                ?: favorite?.pokemon?.summary?.name
                ?: catalog.pokemon.firstOrNull { it.id == pokemonId }?.name
                ?: pokemonKey?.takeIf { pokemonId == null }?.pokemonDisplayName()
                ?: stringResource(R.string.pokemon_details)
        else -> stringResource((currentTab ?: PokedexTab.CATALOG).title)
    }

    fun openPokemon(key: String) {
        if (navController.currentBackStackEntry?.pokemonKey() != key) {
            navController.navigate("pokemon/${Uri.encode(key)}")
        }
    }

    fun closeProfileEditor() {
        trainerViewModel.discardDraftPhoto()
        navController.popBackStack()
    }

    LaunchedEffect(pokemonKey) {
        if (pokemonKey != null) viewModel.selectPokemon(pokemonKey)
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
    LaunchedEffect(trainerViewModel, context, resources) {
        trainerViewModel.events.collect { event ->
            when (event) {
                TrainerProfileEvent.Saved -> {
                    if (navController.currentDestination?.route == EDIT_PROFILE) navController.popBackStack()
                }
                is TrainerProfileEvent.Message -> launch {
                    snackbarHost.showSnackbar(resources.getString(event.text))
                }
                is TrainerProfileEvent.OpenPortfolio -> {
                    if (navController.currentDestination?.route == PokedexTab.PROFILE.route) {
                        val intent = Intent(Intent.ACTION_VIEW)
                            .setDataAndType(event.uri, "application/pdf")
                            .addFlags(Intent.FLAG_GRANT_READ_URI_PERMISSION)
                        try {
                            context.startActivity(intent)
                        } catch (_: ActivityNotFoundException) {
                            launch {
                                snackbarHost.showSnackbar(resources.getString(R.string.trainer_pdf_viewer_unavailable))
                            }
                        }
                    }
                }
            }
        }
    }

    Scaffold(
        snackbarHost = { SnackbarHost(snackbarHost) },
        topBar = {
            TopAppBar(
                title = { Text(title) },
                navigationIcon = {
                    if (showDetails || showFilters || showProfileEditor) {
                        IconButton(
                            enabled = !showProfileEditor || !profileEditingBusy,
                            onClick = {
                                if (showProfileEditor) closeProfileEditor() else navController.popBackStack()
                            },
                        ) {
                            Icon(
                                painter = painterResource(R.drawable.ic_back),
                                contentDescription = stringResource(R.string.back),
                            )
                        }
                    }
                },
                actions = {
                    if (currentTab == PokedexTab.PROFILE) {
                        IconButton(onClick = {
                            trainerViewModel.startEditing()
                            navController.navigate(EDIT_PROFILE) { launchSingleTop = true }
                        }) {
                            Icon(
                                painter = painterResource(R.drawable.ic_edit),
                                contentDescription = stringResource(R.string.trainer_edit),
                            )
                        }
                    }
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
            if (!showDetails && !showFilters && !showProfileEditor) {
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
                        onPokemonClick = { openPokemon(it.toString()) },
                    )
                }
            }
            composable(PokedexTab.FAVORITES.route) {
                FavoritePokemonList(favorites, viewModel::loadFavorites) { openPokemon(it.toString()) }
            }
            composable(PokedexTab.PROFILE.route) {
                TrainerProfileScreen(trainerProfile, portfolioDownloading, trainerViewModel::openPortfolio)
            }
            composable(EDIT_PROFILE) {
                BackHandler {
                    if (!profileEditingBusy) closeProfileEditor()
                }
                EditTrainerProfileScreen(trainerViewModel)
            }
            composable(FILTERS) {
                CatalogFilterScreen(filters) { applied ->
                    viewModel.applyFilters(applied)
                    navController.popBackStack()
                }
            }
            composable(
                route = DETAILS,
                arguments = listOf(navArgument(POKEMON_KEY) { type = NavType.StringType }),
            ) { detailEntry ->
                val key = requireNotNull(detailEntry.pokemonKey())
                when (val state = details[key]) {
                    null, DetailsState.Loading -> LoadingPokemon(Modifier.fillMaxSize())
                    DetailsState.Error -> PokemonLoadError(
                        message = R.string.pokemon_details_error,
                        onRetry = { viewModel.loadPokemon(key) },
                        modifier = Modifier.fillMaxSize(),
                    )
                    is DetailsState.Loaded -> {
                        val saved = loadedFavorites?.entries?.firstOrNull {
                            it.pokemon.summary.id == state.pokemon.summary.id
                        }
                        val sprite = saved?.sprite ?: state.savedSprite ?: state.pokemon.summary.spriteUrl
                        PokemonDetails(state.pokemon, sprite, onEvolutionClick = ::openPokemon)
                    }
                }
            }
        }
    }
}
