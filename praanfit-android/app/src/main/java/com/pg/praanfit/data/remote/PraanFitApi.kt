package com.pg.praanfit.data.remote

import com.pg.praanfit.data.remote.model.VideoDto
import retrofit2.http.GET
import retrofit2.http.Query

interface PraanFitApi {

    @GET("videos/all")
    suspend fun getAllVideos(): List<VideoDto>

    @GET("videos")
    suspend fun getVideosPaginated(
        @Query("page") page: Int,
        @Query("size") size: Int
    ): List<VideoDto>
}
