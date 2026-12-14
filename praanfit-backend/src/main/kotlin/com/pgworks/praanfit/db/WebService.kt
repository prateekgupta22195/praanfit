package com.pgworks.praanfit.db

import com.pgworks.praanfit.model.playlist.PlaylistDetailResult
import com.pgworks.praanfit.model.playlistItems.YoutubePlaylistItemsResult
import com.pgworks.praanfit.model.search.YoutubeSearchResult
import okhttp3.OkHttpClient
import okhttp3.logging.HttpLoggingInterceptor
import retrofit2.Call
import retrofit2.Retrofit
import retrofit2.converter.gson.GsonConverterFactory
import retrofit2.http.GET
import retrofit2.http.Query

interface WebService {

    @GET("search")
    fun getVideosByChannelID(
        @Query("part") part: String,
        @Query("maxResults") maxResults: Int,
        @Query("key") key: String,
        @Query("channelId") channelId: String,
        @Query("order") order: String
    ): Call<YoutubeSearchResult>

    @GET("playlistItems")
    fun getVideosByPlayList(
        @Query("part") part: String,
        @Query("maxResults") maxResults: Int,
        @Query("key") key: String,
        @Query("playlistId") playListId: String
    ): Call<YoutubePlaylistItemsResult>

    @GET("playlists")
    fun getPlayListDetail(
        @Query("part") part: String,
        @Query("maxResults") maxResults: Int,
        @Query("key") key: String,
        @Query("id") playListId: String
    ): Call<PlaylistDetailResult>

    companion object {
        private val client by lazy {
            OkHttpClient.Builder()
                .addInterceptor(HttpLoggingInterceptor().apply {
                    level = HttpLoggingInterceptor.Level.BASIC
                })
                .build()
        }

        private val retrofit by lazy {
            Retrofit.Builder()
                .baseUrl("https://www.googleapis.com/youtube/v3/")
                .addConverterFactory(GsonConverterFactory.create())
                .client(client)
                .build()
        }

        fun getService(): WebService = retrofit.create(WebService::class.java)
    }
}
