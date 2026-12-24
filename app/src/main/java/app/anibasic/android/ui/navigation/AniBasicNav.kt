package app.anibasic.android.ui.navigation

import androidx.compose.animation.animateColorAsState
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.tween
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.slideInHorizontally
import androidx.compose.animation.slideOutHorizontally
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Bookmarks
import androidx.compose.material.icons.rounded.Explore
import androidx.compose.material.icons.rounded.Schedule
import androidx.compose.material.icons.rounded.Person
import androidx.compose.material.icons.rounded.Search
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.drawBehind
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.role
import androidx.compose.ui.semantics.selected
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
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
import app.anibasic.android.ui.components.CinematicLaunchOverlay
import app.anibasic.android.ui.components.LaunchGate
import app.anibasic.android.ui.screens.activity.ActivityScreen
import app.anibasic.android.ui.screens.browse.BrowseCategory
import app.anibasic.android.ui.screens.browse.BrowseScreen
import app.anibasic.android.ui.screens.calendar.CalendarScreen
import app.anibasic.android.ui.screens.collections.CollectionDetailScreen
import app.anibasic.android.ui.screens.collections.CollectionsScreen
import app.anibasic.android.ui.screens.details.AnimeDetailsScreen
import app.anibasic.android.ui.screens.discover.DiscoverScreen
import app.anibasic.android.ui.screens.library.LibraryScreen
import app.anibasic.android.ui.screens.notifications.NotificationSettingsScreen
import app.anibasic.android.ui.screens.profile.ProfileCustomizeScreen
import app.anibasic.android.ui.screens.profile.ProfileScreen
import app.anibasic.android.ui.screens.recommendations.RecommendationsScreen
import app.anibasic.android.ui.screens.search.SearchScreen
import app.anibasic.android.ui.screens.settings.AppearanceScreen
import app.anibasic.android.ui.screens.settings.SettingsScreen
import app.anibasic.android.ui.theme.AniDisplay
import app.anibasic.android.ui.theme.AniRadius
import app.anibasic.android.ui.theme.AniShapes
import app.anibasic.android.ui.theme.AppMotion
import app.anibasic.android.ui.theme.LocalAniGradients
import app.anibasic.android.ui.theme.LocalAniSurfaces
import app.anibasic.android.ui.theme.LocalAppearanceSettings
import app.anibasic.android.ui.theme.aniSurface
import app.anibasic.android.ui.theme.pressScale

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
}

private data class TopDestination(
    val route: String,
    val label: String,
    val icon: ImageVector,
)

private val TopDestinations = listOf(
    TopDestination(Route.Discover.path, "Discover", Icons.Rounded.Explore),
    TopDestination(Route.Search.path, "Search", Icons.Rounded.Search),
    TopDestination(Route.Library.path, "Library", Icons.Rounded.Bookmarks),
    TopDestination(Route.Calendar.path, "Calendar", Icons.Rounded.Schedule),
    TopDestination(Route.Profile.path, "Profile", Icons.Rounded.Person),
)

@Composable
fun AniBasicAppShell(
    navController: NavHostController = rememberNavController(),
) {
    val navBackStackEntry by navController.currentBackStackEntryAsState()
    val currentDestination = navBackStackEntry?.destination
    val currentRoute = currentDestination?.route
    // Activity is no longer a tab, but it has no back affordance of its own, so it keeps the bar.
    val showBottomBar = TopDestinations.any { dest ->
        currentDestination?.hierarchy?.any { it.route == dest.route } == true
    } || currentRoute == Route.Activity.path

    Box(
        modifier = Modifier
            .fillMaxSize()
            .background(MaterialTheme.colorScheme.background),
    ) {
        val appearance = LocalAppearanceSettings.current
        var showSplash by remember { mutableStateOf(LaunchGate.consume()) }
        val navDuration = AppMotion.duration(280, appearance)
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

        if (showBottomBar) {
            val barModifier = when (appearance.navBarStyle) {
                NavBarStyle.FLOATING_PILL -> Modifier
                    .align(Alignment.BottomCenter)
                    .navigationBarsPadding()
                    .padding(start = 16.dp, end = 16.dp, bottom = 10.dp)

                NavBarStyle.DOCKED_BAR -> Modifier
                    .align(Alignment.BottomCenter)
                    .navigationBarsPadding()
                    .padding(start = 10.dp, end = 10.dp, bottom = 8.dp)

                NavBarStyle.COMPACT_ICONS -> Modifier
                    .align(Alignment.BottomCenter)
                    .navigationBarsPadding()
                    .padding(start = 40.dp, end = 40.dp, bottom = 12.dp)
            }
            AniBottomBar(
                currentRoute = currentRoute,
                navBarStyle = appearance.navBarStyle,
                showLabels = appearance.showNavLabels,
                onNavigate = { path -> navController.navigateTab(path) },
                modifier = barModifier,
            )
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

@Composable
private fun AniBottomBar(
    currentRoute: String?,
    navBarStyle: NavBarStyle,
    showLabels: Boolean,
    onNavigate: (String) -> Unit,
    modifier: Modifier = Modifier,
) {
    val appearance = LocalAppearanceSettings.current
    val gradients = LocalAniGradients.current
    val surfaces = LocalAniSurfaces.current
    val rim = gradients.glassRim
    val primary = MaterialTheme.colorScheme.primary
    val shape = when (navBarStyle) {
        NavBarStyle.FLOATING_PILL -> AniShapes.nav
        NavBarStyle.DOCKED_BAR -> RoundedCornerShape(AniRadius.panel)
        NavBarStyle.COMPACT_ICONS -> AniShapes.nav
    }
    val compact = navBarStyle == NavBarStyle.COMPACT_ICONS
    val labelsVisible = showLabels && !compact
    val motionMillis = AppMotion.duration(220, appearance)
    val usesCta = surfaces.useGlass && gradients.glassCta.isNotEmpty()
    Row(
        modifier = modifier
            .fillMaxWidth()
            .aniSurface(shape = shape, floating = true, border = true)
            .drawBehind {
                // Hairline specular wash along the top edge of the floating capsule.
                drawRect(
                    brush = Brush.verticalGradient(
                        colors = listOf(
                            Color.White.copy(alpha = if (surfaces.isDark) 0.22f else 0.55f),
                            Color.Transparent,
                        ),
                        startY = 0f,
                        endY = size.height * 0.55f,
                    ),
                )
            }
            .padding(horizontal = if (compact) 8.dp else 6.dp, vertical = if (compact) 6.dp else 7.dp),
        horizontalArrangement = Arrangement.spacedBy(2.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        TopDestinations.forEach { dest ->
            val selected = currentRoute == dest.route
            val contentColor by animateColorAsState(
                targetValue = if (selected) {
                    if (usesCta) gradients.glassCtaContent else MaterialTheme.colorScheme.onPrimary
                } else {
                    MaterialTheme.colorScheme.onSurfaceVariant
                },
                animationSpec = tween(motionMillis),
                label = "tabTint",
            )
            val pillAlpha by animateFloatAsState(
                targetValue = if (selected) 1f else 0f,
                animationSpec = AppMotion.standardTween(motionMillis),
                label = "tabPill",
            )
            val interactionSource = remember { MutableInteractionSource() }
            Column(
                modifier = Modifier
                    .weight(1f)
                    .heightIn(min = if (compact) 48.dp else 50.dp)
                    .pressScale(interactionSource, 0.94f)
                    .clip(AniShapes.pill)
                    .drawBehind {
                        if (pillAlpha > 0.001f) {
                            // Silver halo blooming around the active destination.
                            drawRoundRect(
                                brush = Brush.radialGradient(
                                    colors = listOf(
                                        primary.copy(alpha = 0.34f * pillAlpha),
                                        Color.Transparent,
                                    ),
                                    center = Offset(size.width / 2f, size.height / 2f),
                                    radius = size.width.coerceAtLeast(size.height) * 0.95f,
                                ),
                                cornerRadius = CornerRadius(size.height / 2f, size.height / 2f),
                            )
                            drawRoundRect(
                                brush = Brush.linearGradient(
                                    colors = if (usesCta) gradients.glassCta else gradients.selectedNav,
                                    start = Offset(0f, 0f),
                                    end = Offset(size.width, size.height),
                                ),
                                alpha = pillAlpha,
                                cornerRadius = CornerRadius(size.height / 2f, size.height / 2f),
                            )
                            // Specular rim hugging the selected capsule: bright top-left fading
                            // into the accent edge, matching every other Liquid Glass pane.
                            val rimBrush = if (surfaces.useGlass && surfaces.glassBorderHighlight && rim.isNotEmpty()) {
                                Brush.linearGradient(
                                    colors = rim,
                                    start = Offset.Zero,
                                    end = Offset(size.width, size.height),
                                )
                            } else {
                                Brush.linearGradient(
                                    colors = listOf(Color.White.copy(alpha = 0.18f), Color.White.copy(alpha = 0.10f)),
                                    start = Offset.Zero,
                                    end = Offset(size.width, size.height),
                                )
                            }
                            drawRoundRect(
                                brush = rimBrush,
                                alpha = pillAlpha,
                                topLeft = Offset(1f, 1f),
                                size = Size(size.width - 2f, size.height - 2f),
                                cornerRadius = CornerRadius(size.height / 2f, size.height / 2f),
                                style = Stroke(width = 1.5f),
                            )
                        }
                    }
                    .semantics(mergeDescendants = true) {
                        role = Role.Tab
                        this.selected = selected
                        contentDescription = dest.label
                    }
                    .clickable(
                        interactionSource = interactionSource,
                        indication = null,
                    ) { onNavigate(dest.route) }
                    .padding(horizontal = 3.dp, vertical = if (compact) 9.dp else 6.dp),
                horizontalAlignment = Alignment.CenterHorizontally,
                verticalArrangement = Arrangement.Center,
            ) {
                Icon(
                    imageVector = dest.icon,
                    contentDescription = null,
                    tint = contentColor,
                    modifier = Modifier.size(if (compact) 21.dp else 22.dp),
                )
                if (labelsVisible) {
                    Spacer(Modifier.height(2.dp))
                    Text(
                        text = dest.label,
                        style = MaterialTheme.typography.labelSmall.copy(
                            fontFamily = AniDisplay,
                            fontSize = 11.sp,
                            lineHeight = 13.sp,
                            letterSpacing = 0.1.sp,
                        ),
                        color = contentColor,
                        fontWeight = if (selected) FontWeight.SemiBold else FontWeight.Medium,
                        maxLines = 1,
                        softWrap = false,
                        overflow = TextOverflow.Ellipsis,
                    )
                }
            }
        }
    }
}
