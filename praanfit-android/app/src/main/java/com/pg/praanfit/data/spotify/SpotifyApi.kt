package com.pg.praanfit.data.spotify

import retrofit2.http.FieldMap
import retrofit2.http.FormUrlEncoded
import retrofit2.http.GET
import retrofit2.http.Header
import retrofit2.http.POST
import retrofit2.http.Path
import retrofit2.http.Query

interface SpotifyApi {

    @FormUrlEncoded
    @POST("https://accounts.spotify.com/api/token")
    suspend fun getToken(@FieldMap fields: Map<String, String>): SpotifyTokenResponse

    @GET("https://api.spotify.com/v1/search")
    suspend fun searchPlaylists(
        @Query("q") query: String,
        @Query("type") type: String = "playlist",
        @Query("market") market: String = "from_token",
        @Query("limit") limit: Int = 10,
        @Header("Authorization") auth: String
    ): SpotifySearchResponse

    @GET("https://api.spotify.com/v1/playlists/{id}/items")
    suspend fun getPlaylistItems(
        @Path("id") playlistId: String,
        @Query("offset") offset: Int,
        @Query("limit") limit: Int = 50,
        @Query("market") market: String = "from_token",
        @Header("Authorization") auth: String
    ): SpotifyPlaylistItemsResponse
}
