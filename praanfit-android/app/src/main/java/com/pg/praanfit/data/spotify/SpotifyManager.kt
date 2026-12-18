package com.pg.praanfit.data.spotify

import android.app.Activity
import android.content.Context
import android.content.Intent
import android.graphics.Bitmap
import android.net.Uri
import android.util.Log
import androidx.datastore.preferences.core.edit
import androidx.datastore.preferences.core.stringPreferencesKey
import com.pg.praanfit.BuildConfig
import com.pg.praanfit.data.preferences.dataStore
import com.spotify.android.appremote.api.ConnectionParams
import com.spotify.android.appremote.api.Connector
import com.spotify.android.appremote.api.error.CouldNotFindSpotifyApp
import com.spotify.android.appremote.api.error.NotLoggedInException
import com.spotify.android.appremote.api.SpotifyAppRemote
import com.spotify.protocol.types.Image
import com.spotify.protocol.types.ImageUri
import com.spotify.sdk.android.auth.AuthorizationClient
import com.spotify.sdk.android.auth.AuthorizationRequest
import com.spotify.sdk.android.auth.AuthorizationResponse
import com.spotify.sdk.android.auth.PKCEInformationFactory
import dagger.hilt.android.qualifiers.ApplicationContext
import javax.inject.Inject
import javax.inject.Singleton
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.Job
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.launch
import retrofit2.HttpException

@Singleton
class SpotifyManager @Inject constructor(
    @ApplicationContext private val context: Context,
    private val spotifyApi: SpotifyApi
) {
    private var spotifyAppRemote: SpotifyAppRemote? = null

    // Callbacks from an attempt that was cancelled or replaced must not change the state.
    private var attempt = 0
    private val scope = CoroutineScope(SupervisorJob() + Dispatchers.Main.immediate)
    private var timeoutJob: Job? = null

    private val _connectionState = MutableStateFlow(SpotifyConnectionState.DISCONNECTED)
    val connectionState: StateFlow<SpotifyConnectionState> = _connectionState

    private val _isPlaying = MutableStateFlow(false)
    val isPlaying: StateFlow<Boolean> = _isPlaying

    private val _currentPlaylistId = MutableStateFlow<String?>(null)
    val currentPlaylistId: StateFlow<String?> = _currentPlaylistId

    private val _nowPlaying = MutableStateFlow<NowPlaying?>(null)
    val nowPlaying: StateFlow<NowPlaying?> = _nowPlaying

    private val _playbackError = MutableStateFlow<String?>(null)
    val playbackError: StateFlow<String?> = _playbackError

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
        when (_connectionState.value) {
            SpotifyConnectionState.CONNECTING -> return
            // A connection that Spotify dropped still says CONNECTED until we notice.
            SpotifyConnectionState.CONNECTED -> if (liveRemote() != null) return
            else -> Unit
        }
        val thisAttempt = ++attempt
        _connectionState.value = SpotifyConnectionState.CONNECTING
        startTimeout(thisAttempt)
        val connectionParams = ConnectionParams.Builder(BuildConfig.SPOTIFY_CLIENT_ID)
            .setRedirectUri(BuildConfig.SPOTIFY_REDIRECT_URI)
            .showAuthView(true)
            .build()

        SpotifyAppRemote.connect(context, connectionParams, object : Connector.ConnectionListener {
            override fun onConnected(remote: SpotifyAppRemote) {
                if (thisAttempt != attempt) {
                    // Cancelled while connecting: don't keep a connection nobody is using.
                    SpotifyAppRemote.disconnect(remote)
                    return
                }
                timeoutJob?.cancel()
                spotifyAppRemote = remote
                _connectionState.value = SpotifyConnectionState.CONNECTED
                subscribeToPlayerState(remote)
            }

            override fun onFailure(throwable: Throwable) {
                if (thisAttempt != attempt) return
                timeoutJob?.cancel()
                // Type checks, not class names: R8 renames the SDK's exception classes in release.
                _connectionState.value = when (throwable) {
                    is CouldNotFindSpotifyApp -> SpotifyConnectionState.APP_NOT_INSTALLED
                    is NotLoggedInException -> SpotifyConnectionState.NOT_LOGGED_IN
                    else -> SpotifyConnectionState.ERROR
                }
                Log.e("SpotifyManager", "Connection failed", throwable)
            }
        })
    }

    // The SDK can stay silent, for example when Spotify is killed mid-connect. Don't spin forever.
    // A late success is still accepted, so this only unblocks the screen.
    private fun startTimeout(forAttempt: Int) {
        timeoutJob?.cancel()
        timeoutJob = scope.launch {
            delay(CONNECT_TIMEOUT_MS)
            if (forAttempt == attempt && _connectionState.value == SpotifyConnectionState.CONNECTING) {
                _connectionState.value = SpotifyConnectionState.ERROR
            }
        }
    }

    fun disconnect() {
        attempt++
        timeoutJob?.cancel()
        spotifyAppRemote?.let { SpotifyAppRemote.disconnect(it) }
        resetPlayback()
        _connectionState.value = SpotifyConnectionState.DISCONNECTED
    }

    private fun resetPlayback() {
        spotifyAppRemote = null
        _isPlaying.value = false
        _currentPlaylistId.value = null
        _nowPlaying.value = null
    }

    /** The remote if it is still connected. Otherwise the connection is marked lost. */
    private fun liveRemote(): SpotifyAppRemote? {
        val remote = spotifyAppRemote ?: return null
        if (remote.isConnected) return remote
        onConnectionLost()
        return null
    }

    // Spotify was closed or killed. Back to DISCONNECTED so the screen offers to connect again.
    private fun onConnectionLost() {
        if (_connectionState.value != SpotifyConnectionState.CONNECTED) return
        Log.w("SpotifyManager", "Connection to Spotify lost")
        spotifyAppRemote?.let { SpotifyAppRemote.disconnect(it) }
        resetPlayback()
        _connectionState.value = SpotifyConnectionState.DISCONNECTED
    }

    private fun subscribeToPlayerState(remote: SpotifyAppRemote) {
        remote.playerApi.subscribeToPlayerState().setEventCallback { state ->
            _isPlaying.value = !state.isPaused
            val track = state.track
            if (track == null) {
                _nowPlaying.value = null
                return@setEventCallback
            }
            val previous = _nowPlaying.value?.takeIf { it.uri == track.uri }
            // A new song means the earlier failure no longer applies.
            if (previous == null) _playbackError.value = null
            _nowPlaying.value = NowPlaying(
                uri = track.uri,
                title = track.name.orEmpty(),
                artist = track.artist?.name.orEmpty(),
                artwork = previous?.artwork
            )
            if (previous?.artwork == null) loadArtwork(track.uri, track.imageUri)
        }.setErrorCallback { if (remote === spotifyAppRemote) onConnectionLost() }
        remote.playerApi.subscribeToPlayerContext().setEventCallback { playerContext ->
            val uri = playerContext.uri
            _currentPlaylistId.value =
                if (uri.contains("playlist:")) uri.substringAfterLast(':') else null
        }.setErrorCallback { if (remote === spotifyAppRemote) onConnectionLost() }
    }

    private fun loadArtwork(trackUri: String, imageUri: ImageUri) {
        spotifyAppRemote?.imagesApi?.getImage(imageUri, Image.Dimension.THUMBNAIL)
            ?.setResultCallback { bitmap ->
                _nowPlaying.value?.takeIf { it.uri == trackUri }?.let {
                    _nowPlaying.value = it.copy(artwork = bitmap)
                }
            }
    }

    /** Plays a playlist, from the song at [position] if one is given. */
    fun playPlaylist(playlistId: String, position: Int? = null) {
        val player = liveRemote()?.playerApi ?: return
        val uri = "spotify:playlist:$playlistId"
        _playbackError.value = null
        // Shown straight away; Spotify confirms it through the player context.
        val previous = _currentPlaylistId.value
        _currentPlaylistId.value = playlistId
        val call = if (position == null) player.play(uri) else player.skipToIndex(uri, position)
        call.setErrorCallback {
            // Back to what was really playing, unless Spotify has already moved on.
            if (_currentPlaylistId.value == playlistId) _currentPlaylistId.value = previous
            _playbackError.value = "Spotify couldn't play that. Choosing a song needs Premium."
        }
    }

    fun togglePlayback() {
        val remote = liveRemote() ?: return
        if (_isPlaying.value) {
            remote.playerApi.pause()
        } else {
            remote.playerApi.resume()
        }
    }

    fun skipNext() {
        liveRemote()?.playerApi?.skipNext()
    }

    fun skipPrevious() {
        liveRemote()?.playerApi?.skipPrevious()
    }

    // Throws on failure. Capped, so a huge playlist doesn't mean dozens of requests.
    suspend fun playlistSongs(playlistId: String): List<PlaylistSong> = withToken { token ->
        val songs = mutableListOf<PlaylistSong>()
        var offset = 0
        do {
            val page = spotifyApi.getPlaylistItems(playlistId, offset, auth = token)
            val entries = page.items.orEmpty()
            entries.forEachIndexed { index, entry ->
                val track = entry?.track ?: return@forEachIndexed
                songs += PlaylistSong(
                    position = offset + index,
                    title = track.name.orEmpty(),
                    artist = track.artists.orEmpty().mapNotNull { it.name }.joinToString(),
                    durationMs = track.durationMs
                )
            }
            offset += entries.size
        } while (page.next != null && entries.isNotEmpty() && offset < MAX_SONGS)
        songs
    }

    private suspend fun <T> withToken(block: suspend (String) -> T): T {
        suspend fun attempt() = block(getStoredToken() ?: error("Not logged in to Spotify"))
        return try {
            attempt()
        } catch (e: HttpException) {
            if (e.code() != 401) throw e
            refreshStoredToken()
            attempt()
        }
    }

    private companion object {
        const val MAX_SONGS = 200
        const val CONNECT_TIMEOUT_MS = 30_000L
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
                dataStore.edit { it.remove(verifierKey) }
            }
            else -> {
                _loginError.value = "Spotify login was not completed"
                dataStore.edit { it.remove(verifierKey) }
            }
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
    suspend fun searchWorkoutPlaylists(): List<SpotifyPlaylistItem> = withToken { token ->
        val response = spotifyApi.searchPlaylists(query = "workout", auth = token)
        response.playlists?.items?.filterNotNull().orEmpty()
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

data class NowPlaying(
    val uri: String,
    val title: String,
    val artist: String,
    val artwork: Bitmap? = null
)

enum class SpotifyConnectionState {
    DISCONNECTED,
    CONNECTING,
    CONNECTED,
    APP_NOT_INSTALLED,
    NOT_LOGGED_IN,
    ERROR
}
