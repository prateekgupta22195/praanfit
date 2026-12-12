package com.pg.pranfit.data.spotify

import android.content.Context
import android.content.Intent
import android.net.Uri
import android.util.Base64
import android.util.Log
import androidx.datastore.preferences.core.edit
import androidx.datastore.preferences.core.stringPreferencesKey
import com.pg.pranfit.BuildConfig
import com.pg.pranfit.data.preferences.dataStore
import com.spotify.android.appremote.api.ConnectionParams
import com.spotify.android.appremote.api.Connector
import com.spotify.android.appremote.api.SpotifyAppRemote
import dagger.hilt.android.qualifiers.ApplicationContext
import kotlinx.coroutines.channels.awaitClose
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.callbackFlow
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.flow.map
import okhttp3.HttpUrl.Companion.toHttpUrlOrNull
import java.security.MessageDigest
import java.security.SecureRandom
import javax.inject.Inject
import javax.inject.Singleton

@Singleton
class SpotifyManager @Inject constructor(
    @ApplicationContext private val context: Context,
    private val spotifyApi: SpotifyApi
) {
    private var spotifyAppRemote: SpotifyAppRemote? = null
    private var codeVerifier: String = generateCodeVerifier()

    private val _connectionState = MutableStateFlow(SpotifyConnectionState.DISCONNECTED)
    val connectionState: StateFlow<SpotifyConnectionState> = _connectionState

    private val _isPlaying = MutableStateFlow(false)
    val isPlaying: StateFlow<Boolean> = _isPlaying

    private val _currentPlaylistId = MutableStateFlow<String?>(null)
    val currentPlaylistId: StateFlow<String?> = _currentPlaylistId

    private val dataStore = context.dataStore

    private val accessTokenKey = stringPreferencesKey("spotify_access_token")
    private val refreshTokenKey = stringPreferencesKey("spotify_refresh_token")
    private val tokenTypeKey = stringPreferencesKey("spotify_token_type")

    val hasStoredToken: Flow<Boolean> = dataStore.data.map { prefs ->
        prefs[refreshTokenKey] != null
    }

    fun connectToSpotify() {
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
                _connectionState.value = when {
                    throwable.javaClass.simpleName == "CouldNotFindSpotifyApp" ->
                        SpotifyConnectionState.APP_NOT_INSTALLED
                    throwable.javaClass.simpleName == "NotLoggedInException" ->
                        SpotifyConnectionState.NOT_LOGGED_IN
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

    fun startAuthFlow(): Intent {
        codeVerifier = generateCodeVerifier()
        val codeChallenge = generateCodeChallenge(codeVerifier)
        val authorizeUrl = "https://accounts.spotify.com/authorize"
            .toHttpUrlOrNull()!!
            .newBuilder()
            .addQueryParameter("client_id", BuildConfig.SPOTIFY_CLIENT_ID)
            .addQueryParameter("scope", "playlist-modify-public user-read-private")
            .addQueryParameter("redirect_uri", BuildConfig.SPOTIFY_REDIRECT_URI)
            .addQueryParameter("code_challenge_method", "S256")
            .addQueryParameter("response_type", "code")
            .addQueryParameter("code_challenge", codeChallenge)
            .addQueryParameter("state", "pranfit_auth")
            .build()
        return Intent(Intent.ACTION_VIEW, Uri.parse(authorizeUrl.toString())).apply {
            addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
        }
    }

    suspend fun handleAuthCallback(code: String): Boolean {
        return try {
            val fields = mapOf(
                "client_id" to BuildConfig.SPOTIFY_CLIENT_ID,
                "grant_type" to "authorization_code",
                "code" to code,
                "redirect_uri" to BuildConfig.SPOTIFY_REDIRECT_URI,
                "code_verifier" to codeVerifier
            )
            val tokenResponse = spotifyApi.getToken(fields)
            saveToken(tokenResponse)
            true
        } catch (e: Exception) {
            Log.e("SpotifyManager", "Auth callback failed", e)
            false
        }
    }

    suspend fun searchWorkoutPlaylists(): List<SpotifyPlaylistItem> {
        val token = getStoredToken() ?: return emptyList()
        return try {
            val response = spotifyApi.searchPlaylists(
                query = "workout",
                auth = "$token"
            )
            response.playlists?.items ?: emptyList()
        } catch (e: Exception) {
            Log.e("SpotifyManager", "Search failed, trying refresh", e)
            if (refreshStoredToken()) {
                val newToken = getStoredToken() ?: return emptyList()
                val response = spotifyApi.searchPlaylists(
                    query = "workout",
                    auth = "$newToken"
                )
                response.playlists?.items ?: emptyList()
            } else {
                emptyList()
            }
        }
    }

    private suspend fun getStoredToken(): String? {
        val prefs = dataStore.data.first()
        val tokenType = prefs[tokenTypeKey] ?: "Bearer"
        val accessToken = prefs[accessTokenKey] ?: return null
        return "$tokenType $accessToken"
    }

    private suspend fun refreshStoredToken(): Boolean {
        val prefs = dataStore.data.first()
        val refreshToken = prefs[refreshTokenKey] ?: return false
        return try {
            val fields = mapOf(
                "client_id" to BuildConfig.SPOTIFY_CLIENT_ID,
                "grant_type" to "refresh_token",
                "refresh_token" to refreshToken
            )
            val tokenResponse = spotifyApi.getToken(fields)
            saveToken(tokenResponse)
            true
        } catch (e: Exception) {
            Log.e("SpotifyManager", "Token refresh failed", e)
            false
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

    private fun generateCodeVerifier(): String {
        val random = SecureRandom()
        val bytes = ByteArray(64)
        random.nextBytes(bytes)
        return Base64.encodeToString(bytes, Base64.URL_SAFE or Base64.NO_WRAP or Base64.NO_PADDING)
    }

    private fun generateCodeChallenge(verifier: String): String {
        val bytes = verifier.toByteArray(Charsets.US_ASCII)
        val digest = MessageDigest.getInstance("SHA-256").digest(bytes)
        return Base64.encodeToString(digest, Base64.URL_SAFE or Base64.NO_WRAP or Base64.NO_PADDING)
    }
}

enum class SpotifyConnectionState {
    DISCONNECTED,
    CONNECTING,
    CONNECTED,
    APP_NOT_INSTALLED,
    NOT_LOGGED_IN,
    ERROR
}
