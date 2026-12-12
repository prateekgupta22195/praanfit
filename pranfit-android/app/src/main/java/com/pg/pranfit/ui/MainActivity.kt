package com.pg.pranfit.ui

import android.content.Intent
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
import androidx.compose.ui.Modifier
import androidx.hilt.navigation.compose.hiltViewModel
import androidx.navigation.NavHostController
import androidx.navigation.compose.NavHost
import androidx.navigation.compose.composable
import androidx.navigation.compose.currentBackStackEntryAsState
import androidx.navigation.compose.rememberNavController
import com.pg.pranfit.data.spotify.SpotifyManager
import com.pg.pranfit.ui.home.HomeScreen
import com.pg.pranfit.ui.navigation.PranfitScreen
import com.pg.pranfit.ui.onboarding.OnboardingScreen
import com.pg.pranfit.ui.onboarding.OnboardingViewModel
import com.pg.pranfit.ui.playlist.PlaylistScreen
import com.pg.pranfit.ui.running.RunningScreen
import com.pg.pranfit.ui.theme.PranfitTheme
import com.pg.pranfit.ui.videos.VideosScreen
import com.spotify.sdk.android.auth.AuthorizationClient
import com.spotify.sdk.android.auth.AuthorizationResponse
import dagger.hilt.android.AndroidEntryPoint
import kotlinx.coroutines.MainScope
import kotlinx.coroutines.launch
import javax.inject.Inject

@AndroidEntryPoint
class MainActivity : ComponentActivity() {

    @Inject
    lateinit var spotifyManager: SpotifyManager

    private val scope = MainScope()

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        enableEdgeToEdge()
        setContent {
            PranfitTheme {
                PranfitApp()
            }
        }
    }

    @Suppress("DEPRECATION")
    override fun onActivityResult(requestCode: Int, resultCode: Int, data: Intent?) {
        super.onActivityResult(requestCode, resultCode, data)
        if (requestCode == SpotifyManager.SPOTIFY_AUTH_REQUEST_CODE) {
            val response = AuthorizationClient.getResponse(resultCode, data)
            scope.launch {
                spotifyManager.handleAuthResponse(response)
            }
        }
    }
}

@Composable
fun PranfitApp() {
    val onboardingViewModel: OnboardingViewModel = hiltViewModel()
    val onboardingCompleted by onboardingViewModel.onboardingCompleted.collectAsState(initial = null)

    when (onboardingCompleted) {
        null -> { /* Loading */ }
        false -> OnboardingScreen(onboardingViewModel)
        true -> MainContent()
    }
}

@Composable
fun MainContent() {
    val navController = rememberNavController()
    val currentBackStack by navController.currentBackStackEntryAsState()
    val currentRoute = currentBackStack?.destination?.route

    Scaffold(
        modifier = Modifier.fillMaxSize(),
        bottomBar = {
            PranfitBottomBar(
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
        PranfitNavHost(
            navController = navController,
            modifier = Modifier.padding(innerPadding)
        )
    }
}

@Composable
fun PranfitBottomBar(
    currentRoute: String?,
    onNavigate: (PranfitScreen) -> Unit
) {
    NavigationBar {
        PranfitScreen.entries.forEach { screen ->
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
fun PranfitNavHost(
    navController: NavHostController,
    modifier: Modifier = Modifier
) {
    NavHost(
        navController = navController,
        startDestination = PranfitScreen.HOME.route,
        modifier = modifier
    ) {
        composable(PranfitScreen.HOME.route) { HomeScreen() }
        composable(PranfitScreen.VIDEOS.route) { VideosScreen() }
        composable(PranfitScreen.RUNNING.route) { RunningScreen() }
        composable(PranfitScreen.PLAYLIST.route) { PlaylistScreen() }
    }
}
