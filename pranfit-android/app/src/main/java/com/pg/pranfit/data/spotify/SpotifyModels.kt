package com.pg.pranfit.data.spotify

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
    val items: List<SpotifyPlaylistItem>
)

data class SpotifyPlaylistItem(
    val id: String,
    val name: String,
    val description: String? = null,
    val images: List<SpotifyImage> = emptyList(),
    val owner: SpotifyOwner? = null,
    val tracks: SpotifyTracks? = null,
    @SerializedName("external_urls") val externalUrls: SpotifyExternalUrls? = null
) {
    fun bestImageUrl(): String = images.maxByOrNull { it.width ?: 0 }?.url ?: ""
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
