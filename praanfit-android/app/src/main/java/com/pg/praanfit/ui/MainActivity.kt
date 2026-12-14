package com.pg.praanfit.ui

import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.padding
import androidx.compose.material3.Icon
import androidx.compose.material3.NavigationBar
import androidx.compose.material3.NavigationBarItem
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.ui.Modifier
import androidx.hilt.navigation.compose.hiltViewModel
import androidx.lifecycle.compose.LifecycleResumeEffect
import androidx.navigation.NavHostController
import androidx.navigation.compose.NavHost
import androidx.navigation.compose.composable
import androidx.navigation.compose.currentBackStackEntryAsState
import androidx.navigation.compose.rememberNavController
import com.pg.praanfit.ui.home.HomeScreen
import com.pg.praanfit.ui.navigation.PraanFitScreen
import com.pg.praanfit.ui.onboarding.AppState
import com.pg.praanfit.ui.onboarding.OnboardingScreen
import com.pg.praanfit.ui.onboarding.OnboardingViewModel
import com.pg.praanfit.ui.playlist.PlaylistScreen
import com.pg.praanfit.ui.running.RunningScreen
import com.pg.praanfit.ui.theme.PraanFitTheme
import com.pg.praanfit.ui.videos.ExpandedPlayer
import com.pg.praanfit.ui.videos.SharedPlayer
import com.pg.praanfit.ui.videos.VideosScreen
import dagger.hilt.android.AndroidEntryPoint

@AndroidEntryPoint
class MainActivity : ComponentActivity() {

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        enableEdgeToEdge()
        setContent {
            PraanFitTheme {
                PraanFitApp()
            }
        }
    }
}

@Composable
fun PraanFitApp() {
    val onboardingViewModel: OnboardingViewModel = hiltViewModel()
    val appState by onboardingViewModel.appState.collectAsState()

    when (appState) {
        AppState.LOADING -> Unit
        AppState.ONBOARDING -> OnboardingScreen(onboardingViewModel)
        AppState.MAIN -> MainContent()
    }
}

@Composable
fun MainContent() {
    val navController = rememberNavController()
    val currentBackStack by navController.currentBackStackEntryAsState()
    val currentRoute = currentBackStack?.destination?.route

    val player = remember { SharedPlayer() }
    // Nothing may play while the app isn't on screen.
    LifecycleResumeEffect(player) {
        player.onHostResume()
        onPauseOrDispose { player.onHostPause() }
    }

    Scaffold(
        modifier = Modifier.fillMaxSize(),
        bottomBar = {
            PraanFitBottomBar(
                currentRoute = currentRoute,
                onNavigate = { screen ->
                    navController.navigate(screen.route) {
                        popUpTo(navController.graph.startDestinationId) { saveState = true }
                        launchSingleTop = true
                        restoreState = true
                    }
                }
            )
        }
    ) { innerPadding ->
        PraanFitNavHost(
            navController = navController,
            player = player,
            modifier = Modifier.padding(innerPadding)
        )
    }
    ExpandedPlayer(player)
}

@Composable
fun PraanFitBottomBar(
    currentRoute: String?,
    onNavigate: (PraanFitScreen) -> Unit
) {
    NavigationBar {
        PraanFitScreen.entries.forEach { screen ->
            NavigationBarItem(
                icon = { Icon(screen.icon, contentDescription = screen.title) },
                label = { Text(screen.title) },
                selected = currentRoute == screen.route,
                onClick = { onNavigate(screen) }
            )
        }
    }
}

@Composable
fun PraanFitNavHost(
    navController: NavHostController,
    player: SharedPlayer,
    modifier: Modifier = Modifier
) {
    NavHost(
        navController = navController,
        startDestination = PraanFitScreen.HOME.route,
        modifier = modifier
    ) {
        composable(PraanFitScreen.HOME.route) { HomeScreen() }
        composable(PraanFitScreen.VIDEOS.route) { VideosScreen(player) }
        composable(PraanFitScreen.RUNNING.route) { RunningScreen() }
        composable(PraanFitScreen.PLAYLIST.route) { PlaylistScreen() }
    }
}
