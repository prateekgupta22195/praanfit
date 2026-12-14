package com.pg.praanfit.data.spotify

import android.app.Activity
import android.content.Context
import android.content.Intent
import android.net.Uri
import android.util.Log
import androidx.datastore.preferences.core.edit
import androidx.datastore.preferences.core.stringPreferencesKey
import com.pg.praanfit.BuildConfig
import com.pg.praanfit.data.preferences.dataStore
import com.spotify.android.appremote.api.ConnectionParams
import com.spotify.android.appremote.api.Connector
import com.spotify.android.appremote.api.SpotifyAppRemote
import com.spotify.sdk.android.auth.AuthorizationClient
import com.spotify.sdk.android.auth.AuthorizationRequest
import com.spotify.sdk.android.auth.AuthorizationResponse
import com.spotify.sdk.android.auth.PKCEInformationFactory
import dagger.hilt.android.qualifiers.ApplicationContext
import javax.inject.Inject
import javax.inject.Singleton
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.flow.map
import retrofit2.HttpException

@Singleton
class SpotifyManager @Inject constructor(
    @ApplicationContext private val context: Context,
    private val spotifyApi: SpotifyApi
) {
    private var spotifyAppRemote: SpotifyAppRemote? = null

    private val _connectionState = MutableStateFlow(SpotifyConnectionState.DISCONNECTED)
    val connectionState: StateFlow<SpotifyConnectionState> = _connectionState

    private val _isPlaying = MutableStateFlow(false)
    val isPlaying: StateFlow<Boolean> = _isPlaying

    private val _currentPlaylistId = MutableStateFlow<String?>(null)
    val currentPlaylistId: StateFlow<String?> = _currentPlaylistId

    private val _loginError = MutableStateFlow<String?>(null)
    val loginError: StateFlow<String?> = _loginError

    private val dataStore = context.dataStore
    private val verifierKey = stringPreferencesKey("spotify_code_verifier")

    private val accessTokenKey = stringPreferencesKey("spotify_access_token")
    private val refreshTokenKey = stringPreferencesKey("spotify_refresh_token")
    private val tokenTypeKey = stringPreferencesKey("spotify_token_type")

    val hasStoredToken: Flow<Boolean> = dataStore.data.map { prefs ->
        prefs[refreshTokenKey] != null
    }

    fun connectToSpotify() {
        val current = _connectionState.value
        if (current == SpotifyConnectionState.CONNECTING || current == SpotifyConnectionState.CONNECTED) return
        _connectionState.value = SpotifyConnectionState.CONNECTING
        val connectionParams = ConnectionParams.Builder(BuildConfig.SPOTIFY_CLIENT_ID)
            .setRedirectUri(BuildConfig.SPOTIFY_REDIRECT_URI)
            .showAuthView(true)
            .build()

        SpotifyAppRemote.connect(context, connectionParams, object : Connector.ConnectionListener {
            override fun onConnected(remote: SpotifyAppRemote) {
                spotifyAppRemote = remote
                _connectionState.value = SpotifyConnectionState.CONNECTED
                subscribeToPlayerState()
            }

            override fun onFailure(throwable: Throwable) {
                _connectionState.value = when (throwable.javaClass.simpleName) {
                    "CouldNotFindSpotifyApp" -> SpotifyConnectionState.APP_NOT_INSTALLED
                    "NotLoggedInException" -> SpotifyConnectionState.NOT_LOGGED_IN
                    else -> SpotifyConnectionState.ERROR
                }
                Log.e("SpotifyManager", "Connection failed", throwable)
            }
        })
    }

    fun disconnect() {
        spotifyAppRemote?.let { SpotifyAppRemote.disconnect(it) }
        spotifyAppRemote = null
        _connectionState.value = SpotifyConnectionState.DISCONNECTED
        _isPlaying.value = false
        _currentPlaylistId.value = null
    }

    private fun subscribeToPlayerState() {
        spotifyAppRemote?.playerApi?.subscribeToPlayerState()?.setEventCallback { state ->
            _isPlaying.value = !state.isPaused
        }
        spotifyAppRemote?.playerApi?.subscribeToPlayerContext()?.setEventCallback { playerContext ->
            val uri = playerContext.uri
            if (uri.startsWith("spotify:playlist:")) {
                _currentPlaylistId.value = uri.removePrefix("spotify:playlist:")
            }
        }
    }

    fun playPlaylist(playlistId: String) {
        spotifyAppRemote?.playerApi?.play("spotify:playlist:$playlistId")
    }

    fun togglePlayback() {
        val remote = spotifyAppRemote ?: return
        if (_isPlaying.value) {
            remote.playerApi.pause()
        } else {
            remote.playerApi.resume()
        }
    }

    // Authorization Code with PKCE: an app can't keep a client secret.
    suspend fun createLoginIntent(activity: Activity): Intent {
        _loginError.value = null
        val pkce = PKCEInformationFactory.create()
        dataStore.edit { it[verifierKey] = pkce.verifier }
        val request = AuthorizationRequest.Builder(
            BuildConfig.SPOTIFY_CLIENT_ID,
            AuthorizationResponse.Type.CODE,
            BuildConfig.SPOTIFY_REDIRECT_URI
        )
            .setScopes(arrayOf("playlist-modify-public", "user-read-private", "app-remote-control"))
            .setPkceInformation(pkce)
            .build()
        return AuthorizationClient.createLoginActivityIntent(activity, request)
    }

    suspend fun handleAuthResponse(response: AuthorizationResponse) {
        when (response.type) {
            AuthorizationResponse.Type.CODE -> exchangeCodeForToken(response.code.orEmpty())
            AuthorizationResponse.Type.ERROR -> {
                Log.e("SpotifyManager", "Auth error: ${response.error}")
                _loginError.value = "Spotify login failed: ${response.error}"
            }
            else -> _loginError.value = "Spotify login was not completed"
        }
    }

    private suspend fun exchangeCodeForToken(code: String) {
        try {
            val verifier = dataStore.data.first()[verifierKey] ?: error("Missing PKCE verifier")
            saveToken(
                spotifyApi.getToken(
                    mapOf(
                        "client_id" to BuildConfig.SPOTIFY_CLIENT_ID,
                        "grant_type" to "authorization_code",
                        "code" to code,
                        "redirect_uri" to BuildConfig.SPOTIFY_REDIRECT_URI,
                        "code_verifier" to verifier
                    )
                )
            )
            dataStore.edit { it.remove(verifierKey) }
        } catch (e: Exception) {
            Log.e("SpotifyManager", "Token exchange failed", e)
            _loginError.value = "Spotify login failed. Please try again."
        }
    }

    // Throws on failure, so an error is never shown as "no playlists".
    suspend fun searchWorkoutPlaylists(): List<SpotifyPlaylistItem> {
        suspend fun search(): List<SpotifyPlaylistItem> {
            val token = getStoredToken() ?: error("Not logged in to Spotify")
            val response = spotifyApi.searchPlaylists(query = "workout", auth = token)
            return response.playlists?.items?.filterNotNull().orEmpty()
        }
        return try {
            search()
        } catch (e: HttpException) {
            if (e.code() != 401) throw e
            refreshStoredToken()
            search()
        }
    }

    private suspend fun getStoredToken(): String? {
        val prefs = dataStore.data.first()
        val tokenType = prefs[tokenTypeKey] ?: "Bearer"
        val accessToken = prefs[accessTokenKey] ?: return null
        return "$tokenType $accessToken"
    }

    private suspend fun refreshStoredToken() {
        val refreshToken = dataStore.data.first()[refreshTokenKey] ?: error("Not logged in to Spotify")
        try {
            saveToken(
                spotifyApi.getToken(
                    mapOf(
                        "client_id" to BuildConfig.SPOTIFY_CLIENT_ID,
                        "grant_type" to "refresh_token",
                        "refresh_token" to refreshToken
                    )
                )
            )
        } catch (e: HttpException) {
            // A rejected refresh token means logging in again.
            if (e.code() == 400) logOut()
            throw e
        }
    }

    private suspend fun logOut() {
        dataStore.edit {
            it.remove(accessTokenKey)
            it.remove(refreshTokenKey)
            it.remove(tokenTypeKey)
        }
    }

    private suspend fun saveToken(response: SpotifyTokenResponse) {
        dataStore.edit { prefs ->
            prefs[accessTokenKey] = response.accessToken
            prefs[tokenTypeKey] = response.tokenType
            response.refreshToken?.let { prefs[refreshTokenKey] = it }
        }
    }

    fun getSpotifyInstallIntent(): Intent =
        Intent(Intent.ACTION_VIEW, Uri.parse("market://details?id=com.spotify.music"))
}

enum class SpotifyConnectionState {
    DISCONNECTED,
    CONNECTING,
    CONNECTED,
    APP_NOT_INSTALLED,
    NOT_LOGGED_IN,
    ERROR
}
