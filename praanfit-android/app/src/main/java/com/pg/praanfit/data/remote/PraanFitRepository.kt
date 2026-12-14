package com.pg.praanfit.data.remote

import com.pg.praanfit.data.remote.model.VideoDto
import javax.inject.Inject
import javax.inject.Singleton

@Singleton
class PraanFitRepository @Inject constructor(
    private val api: PraanFitApi
) {
    suspend fun getAllVideos(): List<VideoDto> = api.getAllVideos()

    suspend fun getVideosPaginated(page: Int, size: Int): List<VideoDto> =
        api.getVideosPaginated(page, size)
}
