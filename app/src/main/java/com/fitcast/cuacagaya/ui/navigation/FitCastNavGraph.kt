package com.fitcast.cuacagaya.ui.navigation

import androidx.compose.animation.core.tween
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.slideInHorizontally
import androidx.compose.animation.slideInVertically
import androidx.compose.animation.slideOutHorizontally
import androidx.compose.animation.slideOutVertically
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.padding
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Scaffold
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateMapOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.Rect
import androidx.compose.ui.platform.LocalContext
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.navigation.NavGraph.Companion.findStartDestination
import androidx.navigation.NavType
import androidx.navigation.compose.NavHost
import androidx.navigation.compose.composable
import androidx.navigation.compose.currentBackStackEntryAsState
import androidx.navigation.compose.rememberNavController
import androidx.navigation.navArgument
import com.fitcast.cuacagaya.data.preferences.UserPreferences
import com.fitcast.cuacagaya.data.preferences.UserPreferencesRepository
import com.fitcast.cuacagaya.ui.auth.AuthViewModel
import com.fitcast.cuacagaya.ui.components.CoachmarkTarget
import com.fitcast.cuacagaya.ui.components.DefaultFitCastCoachmarkSteps
import com.fitcast.cuacagaya.ui.components.FitCastBottomNavBar
import com.fitcast.cuacagaya.ui.components.FitCastCoachmarkOverlay
import com.fitcast.cuacagaya.ui.components.FitCastTab
import com.fitcast.cuacagaya.ui.components.LocalCoachmarkRegistry
import com.fitcast.cuacagaya.ui.home.HomeScreen
import com.fitcast.cuacagaya.ui.home.HomeViewModel
import com.fitcast.cuacagaya.ui.onboarding.AuthScreen
import com.fitcast.cuacagaya.ui.onboarding.FitCastSeamlessSplash
import com.fitcast.cuacagaya.ui.onboarding.LegalDocumentScreen
import com.fitcast.cuacagaya.ui.onboarding.OnboardingScreen
import com.fitcast.cuacagaya.ui.onboarding.ProfileScreen
import com.fitcast.cuacagaya.ui.studio.StudioScreen
import com.fitcast.cuacagaya.ui.wardrobe.AddItemScreen
import com.fitcast.cuacagaya.ui.wardrobe.LaundryScreen
import com.fitcast.cuacagaya.ui.wardrobe.WardrobeScreen
import com.fitcast.cuacagaya.ui.wardrobe.WardrobeViewModel
import kotlinx.coroutines.launch

@Composable
fun FitCastAppRoot(
    authViewModel: AuthViewModel,
    homeViewModel: HomeViewModel,
    wardrobeViewModel: WardrobeViewModel,
    userPreferences: UserPreferencesRepository
) {
    val context = LocalContext.current
    val prefs by userPreferences.preferences.collectAsStateWithLifecycle(initialValue = null)
    val authState by authViewModel.uiState.collectAsStateWithLifecycle()
    val scope = rememberCoroutineScope()
    var splashAnimDone by rememberSaveable { mutableStateOf(false) }

    // Step 0: Seamless Splash continuing directly from Android 12+ AVD (zero black gap, never on backstack)
    val loadedPrefs = prefs
    if (!splashAnimDone || loadedPrefs == null || !authState.isSessionReady) {
        FitCastSeamlessSplash(onFinished = { splashAnimDone = true })
        return
    }

    // Step 1: 2-slide Editorial Intro for first-time users
    if (!loadedPrefs.onboardingCompleted) {
        OnboardingScreen(
            onFinish = {
                scope.launch {
                    userPreferences.setOnboardingCompleted(true)
                }
            }
        )
        return
    }

    // Step 2: Mandatory Login / Register Screen (Google or FitCast Account)
    if (!authState.isSignedIn) {
        AuthScreen(
            authState = authState,
            onSignInWithGoogle = { authViewModel.signInWithGoogle(context) },
            onSignInWithEmail = { email, password -> authViewModel.signInWithEmail(email, password) },
            onRegisterWithEmail = { name, email, password, confirm ->
                authViewModel.registerWithEmail(name, email, password, confirm)
            },
            onClearMessage = authViewModel::clearMessage
        )
        return
    }

    // Step 3: Main App + Gojek-style Interactive Spotlight Coachmark Walkthrough (after login)
    val navController = rememberNavController()
    val backStack by navController.currentBackStackEntryAsState()
    val currentRoute = backStack?.destination?.route
    val dirtyItems by wardrobeViewModel.dirtyItems.collectAsStateWithLifecycle()
    val homeState by homeViewModel.uiState.collectAsStateWithLifecycle()

    val currentTab = FitCastTab.entries.find { it.route == currentRoute }
    val coachmarkTargets = remember { mutableStateMapOf<CoachmarkTarget, Rect>() }
    var tourStepIndex by rememberSaveable { mutableIntStateOf(0) }
    val showAppTour = !loadedPrefs.appTourCompleted && currentTab != null

    fun navigateToTab(route: String) {
        if (navController.currentDestination?.route == route) return
        navController.navigate(route) {
            popUpTo(navController.graph.findStartDestination().id) {
                saveState = true
            }
            launchSingleTop = true
            restoreState = true
        }
    }

    CompositionLocalProvider(LocalCoachmarkRegistry provides coachmarkTargets) {
        Box(modifier = Modifier.fillMaxSize()) {
            Scaffold(
                containerColor = MaterialTheme.colorScheme.background,
                contentWindowInsets = WindowInsets(0, 0, 0, 0),
                bottomBar = {
                    if (currentTab != null) {
                        FitCastBottomNavBar(
                            selectedTab = currentTab,
                            onTabSelected = { tab -> navigateToTab(tab.route) },
                            laundryCount = dirtyItems.size
                        )
                    }
                }
            ) { rootPadding ->
                NavHost(
                    navController = navController,
                    startDestination = FitCastTab.HOME.route,
                    enterTransition = { fadeIn(animationSpec = tween(200)) },
                    exitTransition = { fadeOut(animationSpec = tween(160)) },
                    modifier = Modifier
                        .fillMaxSize()
                        .padding(rootPadding)
                ) {
                    composable(FitCastTab.HOME.route) {
                        HomeScreen(
                            viewModel = homeViewModel,
                            onAboutClick = { navController.navigate("profile") },
                            onNavigateToWardrobe = { navigateToTab(FitCastTab.WARDROBE.route) },
                            onNavigateToStudio = { navigateToTab(FitCastTab.STUDIO.route) },
                            onNavigateToLaundry = { navigateToTab(FitCastTab.LAUNDRY.route) },
                            onAddItemClick = { navController.navigate("add_item") }
                        )
                    }
                    composable(FitCastTab.STUDIO.route) {
                        StudioScreen(
                            viewModel = homeViewModel,
                            onNavigateToWardrobe = { navigateToTab(FitCastTab.WARDROBE.route) },
                            onAboutClick = { navController.navigate("profile") },
                            onAddItemClick = { navController.navigate("add_item") }
                        )
                    }
                    composable(FitCastTab.WARDROBE.route) {
                        WardrobeScreen(
                            viewModel = wardrobeViewModel,
                            onAddClick = { navController.navigate("add_item") },
                            onEditClick = { itemId -> navController.navigate("edit_item/$itemId") },
                            weather = homeState.weather,
                            isLoadingWeather = homeState.isLoadingWeather,
                            onAboutClick = { navController.navigate("profile") },
                            onRefreshGps = homeViewModel::refreshWeatherByGps,
                            onSelectCity = homeViewModel::refreshWeatherByCity,
                            homeState = homeState,
                            onSearchCities = homeViewModel::searchCities,
                            onClearCitySearch = homeViewModel::clearCitySearch,
                            onSelectSearchedCity = homeViewModel::selectSearchedCity,
                            onUpdateBriefing = { enabled, hour, minute ->
                                homeViewModel.updateMorningBriefing(context, enabled, hour, minute)
                            }
                        )
                    }
                    composable(
                        route = "add_item",
                        enterTransition = {
                            slideInVertically(animationSpec = tween(280), initialOffsetY = { it / 5 }) +
                                fadeIn(animationSpec = tween(240))
                        },
                        popExitTransition = {
                            slideOutVertically(animationSpec = tween(240), targetOffsetY = { it / 5 }) +
                                fadeOut(animationSpec = tween(200))
                        }
                    ) {
                        AddItemScreen(
                            viewModel = wardrobeViewModel,
                            onBack = { navController.popBackStack() },
                            onNavigateToWardrobe = {
                                navController.popBackStack()
                                navigateToTab(FitCastTab.WARDROBE.route)
                            }
                        )
                    }
                    composable(
                        route = "edit_item/{itemId}",
                        arguments = listOf(navArgument("itemId") { type = NavType.LongType }),
                        enterTransition = {
                            slideInVertically(animationSpec = tween(280), initialOffsetY = { it / 5 }) +
                                fadeIn(animationSpec = tween(240))
                        },
                        popExitTransition = {
                            slideOutVertically(animationSpec = tween(240), targetOffsetY = { it / 5 }) +
                                fadeOut(animationSpec = tween(200))
                        }
                    ) { backStackEntry ->
                        val itemId = backStackEntry.arguments?.getLong("itemId")
                        AddItemScreen(
                            viewModel = wardrobeViewModel,
                            editItemId = itemId,
                            onBack = { navController.popBackStack() },
                            onNavigateToWardrobe = { navController.popBackStack() }
                        )
                    }
                    composable(FitCastTab.LAUNDRY.route) {
                        LaundryScreen(
                            viewModel = wardrobeViewModel,
                            weather = homeState.weather,
                            isLoadingWeather = homeState.isLoadingWeather,
                            onAboutClick = { navController.navigate("profile") },
                            onRefreshGps = homeViewModel::refreshWeatherByGps,
                            onSelectCity = homeViewModel::refreshWeatherByCity,
                            homeState = homeState,
                            onSearchCities = homeViewModel::searchCities,
                            onClearCitySearch = homeViewModel::clearCitySearch,
                            onSelectSearchedCity = homeViewModel::selectSearchedCity,
                            onUpdateBriefing = { enabled, hour, minute ->
                                homeViewModel.updateMorningBriefing(context, enabled, hour, minute)
                            },
                            onDismissLaundryHint = homeViewModel::dismissLaundryHint
                        )
                    }
                    composable(
                        route = "profile",
                        enterTransition = {
                            slideInHorizontally(animationSpec = tween(240), initialOffsetX = { it / 4 }) +
                                fadeIn(animationSpec = tween(220))
                        },
                        popExitTransition = {
                            slideOutHorizontally(animationSpec = tween(220), targetOffsetX = { it / 4 }) +
                                fadeOut(animationSpec = tween(180))
                        }
                    ) {
                        ProfileScreen(
                            authState = authState,
                            homeState = homeState,
                            onBack = { navController.popBackStack() },
                            onSignInWithGoogle = { authViewModel.signInWithGoogle(context) },
                            onSignOut = { authViewModel.signOut(context) },
                            onDeleteAccount = { authViewModel.deleteAccount(context) },
                            onDeleteLocalData = { authViewModel.deleteAllLocalData() },
                            onRepeatGuide = {
                                tourStepIndex = 0
                                authViewModel.repeatGuides()
                                navController.popBackStack()
                                navigateToTab(FitCastTab.HOME.route)
                            },
                            onOpenPrivacyPolicy = { navController.navigate("legal/privacy") },
                            onOpenDeleteAccountInfo = { navController.navigate("legal/delete_account") },
                            onUpdateBriefing = { enabled, hour, minute ->
                                homeViewModel.updateMorningBriefing(context, enabled, hour, minute)
                            },
                            onClearAuthMessage = authViewModel::clearMessage
                        )
                    }
                    composable("legal/privacy") {
                        LegalDocumentScreen(
                            isDeleteAccountPage = false,
                            isSignedIn = authState.isSignedIn,
                            onBack = { navController.popBackStack() },
                            onDeleteAccountNow = {}
                        )
                    }
                    composable("legal/delete_account") {
                        LegalDocumentScreen(
                            isDeleteAccountPage = true,
                            isSignedIn = authState.isSignedIn,
                            onBack = { navController.popBackStack() },
                            onDeleteAccountNow = { authViewModel.deleteAccount(context) }
                        )
                    }
                }
            }

            if (showAppTour) {
                FitCastCoachmarkOverlay(
                    steps = DefaultFitCastCoachmarkSteps,
                    currentStepIndex = tourStepIndex,
                    targets = coachmarkTargets,
                    onNext = {
                        if (tourStepIndex < DefaultFitCastCoachmarkSteps.lastIndex) {
                            tourStepIndex++
                        }
                    },
                    onPrevious = {
                        if (tourStepIndex > 0) {
                            tourStepIndex--
                        }
                    },
                    onSkip = {
                        scope.launch { userPreferences.setAppTourCompleted(true) }
                    },
                    onFinish = {
                        scope.launch { userPreferences.setAppTourCompleted(true) }
                    }
                )
            }
        }
    }
}
