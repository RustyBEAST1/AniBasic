package app.anibasic.android.ui.navigation

import androidx.compose.animation.core.tween
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.slideInHorizontally
import androidx.compose.animation.slideOutHorizontally
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.Bookmarks
import androidx.compose.material.icons.outlined.Explore
import androidx.compose.material.icons.outlined.Person
import androidx.compose.material.icons.outlined.Schedule
import androidx.compose.material.icons.outlined.Search
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.navigation.NavDestination.Companion.hierarchy
import androidx.navigation.NavGraph.Companion.findStartDestination
import androidx.navigation.NavHostController
import androidx.navigation.NavType
import androidx.navigation.compose.NavHost
import androidx.navigation.compose.composable
import androidx.navigation.compose.currentBackStackEntryAsState
import androidx.navigation.compose.rememberNavController
import androidx.navigation.navArgument
import app.anibasic.android.domain.model.NavBarStyle
import app.anibasic.android.ui.components.AniAppScaffold
import app.anibasic.android.ui.components.AniDockDestination
import app.anibasic.android.ui.components.AniFloatingDock
import app.anibasic.android.ui.components.CinematicLaunchOverlay
import app.anibasic.android.ui.components.LaunchGate
import app.anibasic.android.ui.screens.activity.ActivityScreen
import app.anibasic.android.ui.screens.browse.BrowseCategory
import app.anibasic.android.ui.screens.browse.BrowseScreen
import app.anibasic.android.ui.screens.calendar.CalendarScreen
import app.anibasic.android.ui.screens.collections.CollectionDetailScreen
import app.anibasic.android.ui.screens.collections.CollectionsScreen
import app.anibasic.android.ui.screens.details.AnimeDetailsScreen
import app.anibasic.android.ui.screens.details.CreditsScreen
import app.anibasic.android.ui.screens.details.TrailerPlayerScreen
import app.anibasic.android.ui.screens.discover.DiscoverScreen
import app.anibasic.android.ui.screens.library.LibraryScreen
import app.anibasic.android.ui.screens.notifications.NotificationSettingsScreen
import app.anibasic.android.ui.screens.profile.ProfileCustomizeScreen
import app.anibasic.android.ui.screens.profile.ProfileScreen
import app.anibasic.android.ui.screens.recommendations.RecommendationsScreen
import app.anibasic.android.ui.screens.search.SearchScreen
import app.anibasic.android.ui.screens.settings.AppearanceScreen
import app.anibasic.android.ui.screens.settings.SettingsScreen
import app.anibasic.android.ui.theme.AniLayout
import app.anibasic.android.ui.theme.AppMotion
import app.anibasic.android.ui.theme.LocalAppearanceSettings

sealed class Route(val path: String) {
    data object Discover : Route("discover")
    data object Search : Route("search")
    data object Library : Route("library")
    data object Activity : Route("activity")
    data object Profile : Route("profile")
    data object Browse : Route("browse?category={category}") {
        fun create(category: BrowseCategory? = null): String =
            if (category == null) "browse" else "browse?category=${category.name}"
    }
    data object Settings : Route("settings")
    data object Appearance : Route("appearance")
    data object Calendar : Route("calendar")
    data object Recommendations : Route("recommendations")
    data object Collections : Route("collections")
    data object CollectionDetail : Route("collection/{collectionId}") {
        fun create(collectionId: Long): String = "collection/$collectionId"
    }
    data object Notifications : Route("notifications")
    data object ProfileEdit : Route("profile/edit")
    data object AnimeDetails : Route("details/{animeId}") {
        fun create(animeId: Long): String = "details/$animeId"
    }
    data object Credits : Route("credits/{animeId}") {
        fun create(animeId: Long): String = "credits/$animeId"
    }
    data object Trailer : Route("trailer/{videoId}") {
        fun create(videoId: String): String = "trailer/$videoId"
    }
}

/** The five top-level destinations. Unchanged by the Gilded Night shell. */
private val TopDestinations = listOf(
    AniDockDestination(Route.Discover.path, "Discover", Icons.Outlined.Explore),
    AniDockDestination(Route.Search.path, "Search", Icons.Outlined.Search),
    AniDockDestination(Route.Library.path, "Library", Icons.Outlined.Bookmarks),
    AniDockDestination(Route.Calendar.path, "Calendar", Icons.Outlined.Schedule),
    AniDockDestination(Route.Profile.path, "Profile", Icons.Outlined.Person),
)

@Composable
fun AniBasicAppShell(
    navController: NavHostController = rememberNavController(),
) {
    val navBackStackEntry by navController.currentBackStackEntryAsState()
    val currentDestination = navBackStackEntry?.destination
    val currentRoute = currentDestination?.route
    // Activity is no longer a tab, but it has no back affordance of its own, so it keeps the dock.
    val showDock = TopDestinations.any { dest ->
        currentDestination?.hierarchy?.any { it.route == dest.route } == true
    } || currentRoute == Route.Activity.path

    val appearance = LocalAppearanceSettings.current
    var showSplash by remember { mutableStateOf(LaunchGate.consume()) }
    val navDuration = AppMotion.duration(280, appearance)
    val compactDock = appearance.navBarStyle == NavBarStyle.COMPACT_ICONS
    // Every nav-bar style is the same floating dock; the preference only tunes its margins and
    // whether labels are shown (Floating pill = roomy, Docked bar = wider and closer to the edge,
    // Compact = icons only). Shape, height, selected treatment and clearance stay identical.
    val dockSideMargin = when (appearance.navBarStyle) {
        NavBarStyle.DOCKED_BAR -> AniLayout.dockDockedSideMargin
        NavBarStyle.FLOATING_PILL, NavBarStyle.COMPACT_ICONS -> AniLayout.dockSideMargin
    }
    val dockBottomMargin = when (appearance.navBarStyle) {
        NavBarStyle.DOCKED_BAR -> AniLayout.dockDockedBottomMargin
        NavBarStyle.FLOATING_PILL, NavBarStyle.COMPACT_ICONS -> AniLayout.dockBottomMargin
    }

    Box(modifier = Modifier.fillMaxSize()) {
        AniAppScaffold(
            dockVisible = showDock,
            dockSideMargin = dockSideMargin,
            dockBottomMargin = dockBottomMargin,
            dock = {
                AniFloatingDock(
                    destinations = TopDestinations,
                    currentRoute = currentRoute,
                    onNavigate = { path ->
                        // Repeated taps on the active destination are no-ops: no duplicate entry
                        // and no lost state; navigateTab still owns the tab back-stack behaviour.
                        if (path != currentRoute) navController.navigateTab(path)
                    },
                    modifier = Modifier.fillMaxWidth(),
                    showLabels = appearance.showNavLabels,
                    compact = compactDock,
                )
            },
        ) {
        NavHost(
            navController = navController,
            startDestination = Route.Discover.path,
            modifier = Modifier.fillMaxSize(),
            enterTransition = {
                fadeIn(tween(navDuration)) + slideInHorizontally(tween(navDuration)) { it / 14 }
            },
            exitTransition = {
                fadeOut(tween(navDuration))
            },
            popEnterTransition = {
                fadeIn(tween(navDuration))
            },
            popExitTransition = {
                fadeOut(tween(navDuration)) + slideOutHorizontally(tween(navDuration)) { it / 14 }
            },
        ) {
            composable(Route.Discover.path) {
                DiscoverScreen(
                    onOpenAnime = { id -> navController.navigate(Route.AnimeDetails.create(id)) },
                    onOpenBrowse = { category -> navController.navigate(Route.Browse.create(category)) },
                    onOpenRecommendations = { navController.navigate(Route.Recommendations.path) },
                )
            }
            composable(Route.Search.path) {
                SearchScreen(
                    onOpenAnime = { id -> navController.navigate(Route.AnimeDetails.create(id)) },
                )
            }
            composable(Route.Library.path) {
                LibraryScreen(
                    onOpenAnime = { id -> navController.navigate(Route.AnimeDetails.create(id)) },
                    onOpenDiscover = { navController.navigateTab(Route.Discover.path) },
                    onOpenCollections = { navController.navigate(Route.Collections.path) },
                )
            }
            composable(Route.Calendar.path) {
                CalendarScreen(
                    onOpenAnime = { id -> navController.navigate(Route.AnimeDetails.create(id)) },
                    onOpenNotifications = { navController.navigate(Route.Notifications.path) },
                )
            }
            composable(Route.Activity.path) {
                ActivityScreen(
                    onOpenAnime = { id -> navController.navigate(Route.AnimeDetails.create(id)) },
                    onOpenLibrary = { navController.navigateTab(Route.Library.path) },
                )
            }
            composable(Route.Profile.path) {
                ProfileScreen(
                    onOpenAnime = { id -> navController.navigate(Route.AnimeDetails.create(id)) },
                    onOpenActivity = { navController.navigateTab(Route.Activity.path) },
                    onOpenSettings = { navController.navigate(Route.Settings.path) },
                    onOpenAppearance = { navController.navigate(Route.Appearance.path) },
                    onOpenProfileCustomizer = { navController.navigate(Route.ProfileEdit.path) },
                    onOpenNotifications = { navController.navigate(Route.Notifications.path) },
                )
            }
            composable(
                route = Route.Browse.path,
                arguments = listOf(
                    navArgument("category") {
                        type = NavType.StringType
                        nullable = true
                        defaultValue = null
                    },
                ),
            ) { entry ->
                val category = entry.arguments?.getString("category")
                    ?.let { raw -> BrowseCategory.entries.firstOrNull { it.name == raw } }
                BrowseScreen(
                    initialCategory = category,
                    onBack = { navController.popBackStack() },
                    onOpenAnime = { id -> navController.navigate(Route.AnimeDetails.create(id)) },
                )
            }
            composable(
                route = Route.AnimeDetails.path,
                arguments = listOf(navArgument("animeId") { type = NavType.LongType }),
            ) {
                AnimeDetailsScreen(
                    onBack = { navController.popBackStack() },
                    onOpenAnime = { id -> navController.navigate(Route.AnimeDetails.create(id)) },
                    onOpenCredits = { id -> navController.navigate(Route.Credits.create(id)) },
                    onOpenTrailer = { videoId -> navController.navigate(Route.Trailer.create(videoId)) },
                )
            }
            composable(
                route = Route.Credits.path,
                arguments = listOf(navArgument("animeId") { type = NavType.LongType }),
            ) {
                CreditsScreen(onBack = { navController.popBackStack() })
            }
            composable(
                route = Route.Trailer.path,
                arguments = listOf(navArgument("videoId") { type = NavType.StringType }),
            ) { entry ->
                val videoId = entry.arguments?.getString("videoId").orEmpty()
                TrailerPlayerScreen(
                    videoId = videoId,
                    onBack = { navController.popBackStack() },
                )
            }
            composable(Route.Settings.path) {
                SettingsScreen(
                    onBack = { navController.popBackStack() },
                    onOpenAppearance = { navController.navigate(Route.Appearance.path) },
                )
            }
            composable(Route.Appearance.path) {
                AppearanceScreen(onBack = { navController.popBackStack() })
            }
            composable(Route.Recommendations.path) {
                RecommendationsScreen(
                    onBack = { navController.popBackStack() },
                    onOpenAnime = { id -> navController.navigate(Route.AnimeDetails.create(id)) },
                )
            }
            composable(Route.Collections.path) {
                CollectionsScreen(
                    onBack = { navController.popBackStack() },
                    onOpenCollection = { id -> navController.navigate(Route.CollectionDetail.create(id)) },
                )
            }
            composable(
                route = Route.CollectionDetail.path,
                arguments = listOf(navArgument("collectionId") { type = NavType.LongType }),
            ) {
                CollectionDetailScreen(
                    onBack = { navController.popBackStack() },
                    onOpenAnime = { id -> navController.navigate(Route.AnimeDetails.create(id)) },
                )
            }
            composable(Route.Notifications.path) {
                NotificationSettingsScreen(onBack = { navController.popBackStack() })
            }
            composable(Route.ProfileEdit.path) {
                ProfileCustomizeScreen(onBack = { navController.popBackStack() })
            }
        }
        }

        // Cinematic cold-start reveal: plays once per process and overlays (never blocks) Discover.
        if (showSplash) {
            CinematicLaunchOverlay(onFinished = { showSplash = false })
        }
    }
}

private fun NavHostController.navigateTab(route: String) {
    navigate(route) {
        popUpTo(graph.findStartDestination().id) {
            saveState = true
        }
        launchSingleTop = true
        restoreState = true
    }
}
