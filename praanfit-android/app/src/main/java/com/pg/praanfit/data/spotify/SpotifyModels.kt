package com.pg.praanfit.data.spotify

import com.google.gson.annotations.SerializedName

data class SpotifyTokenResponse(
    @SerializedName("access_token") val accessToken: String,
    @SerializedName("token_type") val tokenType: String,
    @SerializedName("expires_in") val expiresIn: Long,
    @SerializedName("refresh_token") val refreshToken: String? = null,
    @SerializedName("scope") val scope: String? = null
)

data class SpotifySearchResponse(
    val playlists: SpotifyPlaylists?
)

data class SpotifyPlaylists(
    val items: List<SpotifyPlaylistItem?>?
)

data class SpotifyPlaylistItem(
    val id: String,
    val name: String,
    val description: String? = null,
    val images: List<SpotifyImage>? = null,
    val owner: SpotifyOwner? = null,
    @SerializedName(value = "tracks", alternate = ["items"]) val tracks: SpotifyTracks? = null,
    @SerializedName("external_urls") val externalUrls: SpotifyExternalUrls? = null
) {
    fun bestImageUrl(): String = images?.maxByOrNull { it.width ?: 0 }?.url ?: ""
    fun spotifyUri(): String = "spotify:playlist:$id"
    fun webUrl(): String = externalUrls?.spotify ?: "https://open.spotify.com/playlist/$id"
}

data class SpotifyImage(
    val url: String,
    val width: Int? = null,
    val height: Int? = null
)

data class SpotifyOwner(
    @SerializedName("display_name") val displayName: String?
)

data class SpotifyTracks(
    val total: Int?
)

data class SpotifyExternalUrls(
    val spotify: String?
)

data class SpotifyPlaylistItemsResponse(
    val items: List<SpotifyPlaylistEntry?>?,
    val next: String? = null
)

// Spotify renamed "track" to "item"; accept either.
data class SpotifyPlaylistEntry(
    @SerializedName(value = "item", alternate = ["track"]) val track: SpotifyTrack?
)

data class SpotifyTrack(
    val name: String? = null,
    val artists: List<SpotifyArtist>? = null,
    @SerializedName("duration_ms") val durationMs: Long = 0
)

data class SpotifyArtist(val name: String?)

/** A song and its place in the playlist, which is what playback needs. */
data class PlaylistSong(
    val position: Int,
    val title: String,
    val artist: String,
    val durationMs: Long
)
