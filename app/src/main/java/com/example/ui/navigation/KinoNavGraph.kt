package com.example.ui.navigation

import android.net.Uri
import androidx.compose.runtime.Composable
import androidx.lifecycle.viewmodel.compose.viewModel
import androidx.navigation.NavType
import androidx.navigation.compose.NavHost
import androidx.navigation.compose.composable
import androidx.navigation.compose.rememberNavController
import androidx.navigation.navArgument
import com.example.BuildConfig
import com.example.di.AppContainer
import com.example.ui.about.AboutScreen
import com.example.ui.diagnostics.DiagnosticsScreen
import com.example.ui.player.PlayerScreen
import com.example.ui.search.SearchScreen
import com.example.ui.search.SearchViewModel
import com.example.ui.watch.WatchScreen
import com.example.ui.watch.WatchViewModel
import java.util.Locale

object KinoRoutes {
    const val SEARCH = "search"
    const val WATCH_PATTERN = "watch/{kpId}?title={title}&year={year}&rating={rating}&poster={poster}"
    const val PLAYER_PATTERN = "player?url={url}&provider={provider}&title={title}"
    const val ABOUT = "about"
    const val DIAGNOSTICS = "diagnostics"

    fun watch(
        kpId: Long,
        title: String,
        year: Int?,
        rating: Double?,
        posterUrl: String?,
    ): String {
        val ratingStr = rating?.let { String.format(Locale.US, "%.1f", it) }.orEmpty()
        return "watch/$kpId" +
            "?title=${Uri.encode(title)}" +
            "&year=${year ?: -1}" +
            "&rating=${Uri.encode(ratingStr)}" +
            "&poster=${Uri.encode(posterUrl.orEmpty())}"
    }

    fun player(
        iframeUrl: String,
        providerType: String,
        movieTitle: String,
    ): String {
        return "player" +
            "?url=${Uri.encode(iframeUrl)}" +
            "&provider=${Uri.encode(providerType)}" +
            "&title=${Uri.encode(movieTitle)}"
    }
}

@Composable
fun KinoNavGraph(container: AppContainer) {
    val navController = rememberNavController()

    NavHost(
        navController = navController,
        startDestination = KinoRoutes.SEARCH,
    ) {
        composable(KinoRoutes.SEARCH) {
            val searchViewModel: SearchViewModel = viewModel(
                factory = SearchViewModel.Factory(container.repository),
            )
            SearchScreen(
                viewModel = searchViewModel,
                onMovieClick = { movie ->
                    navController.navigate(
                        KinoRoutes.watch(
                            kpId = movie.id,
                            title = movie.title,
                            year = movie.year,
                            rating = movie.rating,
                            posterUrl = movie.posterUrl,
                        )
                    )
                },
                onAboutClick = {
                    navController.navigate(KinoRoutes.ABOUT)
                },
                onDiagnosticsClick = {
                    if (BuildConfig.DEBUG) {
                        navController.navigate(KinoRoutes.DIAGNOSTICS)
                    }
                },
            )
        }

        composable(
            route = KinoRoutes.WATCH_PATTERN,
            arguments = listOf(
                navArgument("kpId") { type = NavType.LongType },
                navArgument("title") {
                    type = NavType.StringType
                    defaultValue = ""
                },
                navArgument("year") {
                    type = NavType.IntType
                    defaultValue = -1
                },
                navArgument("rating") {
                    type = NavType.StringType
                    defaultValue = ""
                },
                navArgument("poster") {
                    type = NavType.StringType
                    defaultValue = ""
                },
            ),
        ) { backStackEntry ->
            val args = backStackEntry.arguments
            val kpId = args?.getLong("kpId") ?: 0L
            val title = args?.getString("title").orEmpty()
            val rawYear = args?.getInt("year") ?: -1
            val year = if (rawYear > 0) rawYear else null
            val rating = args?.getString("rating")?.takeIf { it.isNotBlank() }
            val poster = args?.getString("poster")?.takeIf { it.isNotBlank() }

            val watchViewModel: WatchViewModel = viewModel(
                factory = WatchViewModel.Factory(kpId, container.repository),
            )

            WatchScreen(
                kpId = kpId,
                movieTitle = title,
                movieYear = year,
                movieRating = rating,
                posterUrl = poster,
                viewModel = watchViewModel,
                onBack = { navController.popBackStack() },
                onOpenPlayer = { providerType, iframeUrl ->
                    navController.navigate(
                        KinoRoutes.player(
                            iframeUrl = iframeUrl,
                            providerType = providerType,
                            movieTitle = title,
                        )
                    )
                },
            )
        }

        composable(
            route = KinoRoutes.PLAYER_PATTERN,
            arguments = listOf(
                navArgument("url") {
                    type = NavType.StringType
                    defaultValue = ""
                },
                navArgument("provider") {
                    type = NavType.StringType
                    defaultValue = ""
                },
                navArgument("title") {
                    type = NavType.StringType
                    defaultValue = ""
                },
            ),
        ) { backStackEntry ->
            val args = backStackEntry.arguments
            val iframeUrl = args?.getString("url").orEmpty()
            val providerType = args?.getString("provider").orEmpty()
            val title = args?.getString("title").orEmpty()

            PlayerScreen(
                providerType = providerType,
                iframeUrl = iframeUrl,
                movieTitle = title,
                geckoManager = container.geckoManager,
                onNavigateBack = { navController.popBackStack() },
            )
        }

        composable(KinoRoutes.ABOUT) {
            AboutScreen(onBack = { navController.popBackStack() })
        }

        if (BuildConfig.DEBUG) {
            composable(KinoRoutes.DIAGNOSTICS) {
                DiagnosticsScreen(
                    geckoManager = container.geckoManager,
                    onBack = { navController.popBackStack() },
                )
            }
        }
    }
}
