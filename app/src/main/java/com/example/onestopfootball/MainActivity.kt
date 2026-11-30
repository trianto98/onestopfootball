package com.example.onestopfootball

import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.padding
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.NavigationBar
import androidx.compose.material3.NavigationBarItem
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.navigation.NavType
import androidx.navigation.compose.NavHost
import androidx.navigation.compose.composable
import androidx.navigation.compose.currentBackStackEntryAsState
import androidx.navigation.compose.rememberNavController
import androidx.navigation.navArgument
import com.example.onestopfootball.data.auth.AuthRepository
import com.example.onestopfootball.data.local.AppDatabase
import com.example.onestopfootball.data.local.UserEntity
import com.example.onestopfootball.ui.favorite.FavoriteScreen
import com.example.onestopfootball.ui.login.LoginScreen
import com.example.onestopfootball.ui.register.RegisterScreen
import com.example.onestopfootball.ui.screens.ApiHomeScreen
import com.example.onestopfootball.ui.screens.ApiNewsScreen
import com.example.onestopfootball.ui.screens.LeagueCenterScreen
import com.example.onestopfootball.ui.screens.MatchDetailScreen
import kotlinx.coroutines.launch

class MainActivity : ComponentActivity() {

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)

        val database = AppDatabase.getInstance(applicationContext)

        setContent {
            MaterialTheme {
                OneStopFootballApp(database = database)
            }
        }
    }
}

private data class NavItem(
    val route: String,
    val label: String,
    val icon: String
)

/**
 * Guest-first application.
 * Match, League, and News remain public.
 * Only the Favorite tab asks the user to log in or register.
 */
@Composable
fun OneStopFootballApp(database: AppDatabase) {
    MainAppNavigation(database = database)
}

@Composable
fun MainAppNavigation(database: AppDatabase) {
    val navController = rememberNavController()
    val authRepository = remember(database) {
        AuthRepository(database.userDao())
    }
    val coroutineScope = rememberCoroutineScope()

    var activeUser by remember {
        mutableStateOf<UserEntity?>(null)
    }
    var sessionLoaded by remember {
        mutableStateOf(false)
    }

    // Restore a previously active local Room session.
    LaunchedEffect(authRepository) {
        activeUser = authRepository.getActiveUser()
        sessionLoaded = true
    }

    val navItems = listOf(
        NavItem("match", "Match", "⚽"),
        NavItem("league", "League", "🏆"),
        NavItem("news", "News", "📰"),
        NavItem("favorite", "Favorite", "⭐")
    )

    val backStackEntry by navController.currentBackStackEntryAsState()
    val currentRoute = backStackEntry?.destination?.route
    val isMatchDetail = currentRoute?.startsWith("match_detail") == true

    Scaffold(
        bottomBar = {
            if (!isMatchDetail) {
                NavigationBar {
                    navItems.forEach { item ->
                        val isSelected = when (item.route) {
                            "favorite" -> currentRoute == "favorite" || currentRoute == "register"
                            else -> currentRoute == item.route
                        }

                        NavigationBarItem(
                            selected = isSelected,
                            onClick = {
                                navController.navigate(item.route) {
                                    popUpTo("match") {
                                        saveState = true
                                    }
                                    launchSingleTop = true
                                    restoreState = true
                                }
                            },
                            icon = { Text(item.icon) },
                            label = { Text(item.label) }
                        )
                    }
                }
            }
        }
    ) { innerPadding ->
        NavHost(
            navController = navController,
            startDestination = "match",
            modifier = Modifier.padding(innerPadding)
        ) {

            // ------------------------------------
            // MATCH: PUBLIC FOR GUEST AND USERS
            // ------------------------------------
            composable("match") {
                ApiHomeScreen(
                    onFixtureClick = { fixtureId ->
                        navController.navigate("match_detail/$fixtureId")
                    }
                )
            }

            // ------------------------------------
            // LEAGUE: PUBLIC FOR GUEST AND USERS
            // ------------------------------------
            composable("league") {
                LeagueCenterScreen()
            }

            // ------------------------------------
            // NEWS: PUBLIC FOR GUEST AND USERS
            // ------------------------------------
            composable("news") {
                ApiNewsScreen()
            }

            // ------------------------------------
            // FAVORITE: LOCAL LOGIN OR DASHBOARD
            // ------------------------------------
            composable("favorite") {
                when {
                    !sessionLoaded -> {
                        Box(
                            modifier = Modifier.fillMaxSize(),
                            contentAlignment = Alignment.Center
                        ) {
                            CircularProgressIndicator()
                        }
                    }

                    activeUser == null -> {
                        LoginScreen(
                            authRepository = authRepository,
                            onLoginSuccess = { user ->
                                activeUser = user
                            },
                            onRegisterClick = {
                                navController.navigate("register") {
                                    launchSingleTop = true
                                }
                            }
                        )
                    }

                    else -> {
                        FavoriteScreen(
                            user = activeUser!!,
                            authRepository = authRepository,
                            onUserUpdated = { updatedUser ->
                                activeUser = updatedUser
                            },
                            onLogout = {
                                coroutineScope.launch {
                                    authRepository.logout()
                                    activeUser = null
                                }
                            },
                            onFixtureClick = { fixtureId ->
                                navController.navigate("match_detail/$fixtureId")
                            }
                        )
                    }
                }
            }

            // ------------------------------------
            // REGISTER: OPENED FROM FAVORITE LOGIN
            // ------------------------------------
            composable("register") {
                RegisterScreen(
                    authRepository = authRepository,
                    onRegisterSuccess = { user ->
                        activeUser = user
                        val returnedToFavorite = navController.popBackStack(
                            route = "favorite",
                            inclusive = false
                        )
                        if (!returnedToFavorite) {
                            navController.navigate("favorite") {
                                popUpTo("match") {
                                    inclusive = false
                                }
                                launchSingleTop = true
                            }
                        }
                    },
                    onLoginClick = {
                        navController.popBackStack()
                    }
                )
            }

            // ------------------------------------
            // MATCH DETAIL: PUBLIC
            // ------------------------------------
            composable(
                route = "match_detail/{fixtureId}",
                arguments = listOf(
                    navArgument("fixtureId") {
                        type = NavType.IntType
                    }
                )
            ) { entry ->
                val fixtureId = entry.arguments?.getInt("fixtureId") ?: 0
                MatchDetailScreen(
                    fixtureId = fixtureId,
                    onBack = {
                        navController.popBackStack()
                    }
                )
            }
        }
    }
}