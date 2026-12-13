package com.pg.pranfit.data.remote

import com.pg.pranfit.data.remote.model.PlaylistDto
import com.pg.pranfit.data.remote.model.VideoDto
import javax.inject.Inject
import javax.inject.Singleton

@Singleton
class PraanFitRepository @Inject constructor(
    private val api: PraanFitApi
) {
    suspend fun getAllVideos(): List<VideoDto> = api.getAllVideos()

    suspend fun getVideosPaginated(page: Int, size: Int): List<VideoDto> =
        api.getVideosPaginated(page, size)

    suspend fun getAllPlaylists(): List<PlaylistDto> = api.getAllPlaylists()

    suspend fun getPlaylist(id: String): PlaylistDto = api.getPlaylist(id)
}
