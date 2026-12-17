package com.pgworks.praanfit.scheduler

import com.pgworks.praanfit.config.YoutubeConfig
import com.pgworks.praanfit.db.WebService
import com.pgworks.praanfit.db.repo.PlayListRepository
import com.pgworks.praanfit.db.repo.VideoRepository
import com.pgworks.praanfit.db.table.PlayList
import com.pgworks.praanfit.db.table.Video
import com.pgworks.praanfit.model.playlist.PlaylistItem
import com.pgworks.praanfit.toThumbnails
import com.pgworks.praanfit.toVideos
import org.slf4j.LoggerFactory
import org.springframework.scheduling.annotation.Scheduled
import org.springframework.stereotype.Component
import retrofit2.Call
import java.io.IOException

private const val DAY_MS = 24 * 60 * 60 * 1000L
private const val RETRY_MS = 15 * 60 * 1000L

/** A YouTube call that failed with an HTTP error, e.g. an exhausted quota (403). */
private class YoutubeException(message: String) : IOException(message)

/** The body of a successful response. An error response throws instead of looking like "no data". */
private fun <T : Any> Call<T>.bodyOrThrow(): T {
    val response = execute()
    if (!response.isSuccessful) {
        val detail = response.errorBody()?.string()?.take(300).orEmpty()
        throw YoutubeException("YouTube answered ${response.code()}: $detail")
    }
    return response.body() ?: throw YoutubeException("YouTube sent an empty response")
}

@Component
class Cron(
    private val videoRepository: VideoRepository,
    private val playlistRepository: PlayListRepository,
    private val youtubeConfig: YoutubeConfig
) {
    private val logger = LoggerFactory.getLogger(javaClass)

    // Set when the last fetch had a failure, so the retry below knows to run it again.
    @Volatile private var videosStale = false
    @Volatile private var playlistsStale = false

    @Scheduled(fixedRate = DAY_MS)
    fun fetchLatestVideos() {
        if (youtubeConfig.apiKey.isBlank()) {
            logger.warn("YouTube API key not configured, skipping video fetch")
            return
        }
        logger.info("Fetching latest videos...")
        var failures = 0
        // One channel failing must not stop the others.
        for (channelId in youtubeConfig.channelIds) {
            if (channelId.isBlank()) continue
            try {
                val result = WebService.getService().getVideosByChannelID(
                    "snippet,id", 50, youtubeConfig.apiKey, channelId, "date"
                ).bodyOrThrow()
                videoRepository.saveAll(result.toVideos())
            } catch (e: Exception) {
                failures++
                logger.error("Error fetching videos for channel $channelId", e)
            }
        }
        videosStale = failures > 0
        if (failures == 0) logger.info("Video fetch complete") else logger.warn("Video fetch finished with $failures failed channel(s)")
    }

    // Playlists used to load once at startup, so they never refreshed.
    @Scheduled(initialDelay = 5000, fixedRate = DAY_MS)
    fun fetchPlaylists() {
        if (youtubeConfig.apiKey.isBlank() || youtubeConfig.playlistIds.isBlank()) {
            logger.warn("YouTube config not set, skipping playlist fetch")
            return
        }
        logger.info("Fetching playlists...")
        val items = try {
            WebService.getService().getPlayListDetail(
                "snippet,id", 50, youtubeConfig.apiKey, youtubeConfig.playlistIds
            ).bodyOrThrow().items.orEmpty()
        } catch (e: Exception) {
            playlistsStale = true
            logger.error("Error fetching playlists", e)
            return
        }

        var failures = 0
        items.forEach { item ->
            val playlistId = item.id ?: return@forEach
            try {
                savePlaylist(playlistId, item)
            } catch (e: Exception) {
                failures++
                logger.error("Error fetching playlist $playlistId", e)
            }
        }
        playlistsStale = failures > 0
        if (failures == 0) logger.info("Playlist fetch complete") else logger.warn("Playlist fetch finished with $failures failed playlist(s)")
    }

    // A failed fetch is tried again soon, not after a whole day.
    @Scheduled(initialDelay = RETRY_MS, fixedDelay = RETRY_MS)
    fun retryFailedFetches() {
        if (videosStale) fetchLatestVideos()
        if (playlistsStale) fetchPlaylists()
    }

    private fun savePlaylist(playlistId: String, item: PlaylistItem) {
        val playListVideos = WebService.getService().getVideosByPlayList(
            "snippet,id", 50, youtubeConfig.apiKey, playlistId
        ).bodyOrThrow()

        val videos = playListVideos.items.orEmpty().map { pv ->
            Video(
                id = pv.snippet.resourceId.videoId,
                title = pv.snippet.title,
                description = pv.snippet.description,
                publishedAt = pv.snippet.publishedAt,
                channelTitle = pv.snippet.channelTitle,
                thumbnails = pv.snippet.thumbnails?.toThumbnails() ?: mutableListOf()
            )
        }

        playlistRepository.save(
            PlayList(
                id = playlistId,
                title = item.snippet?.title,
                description = item.snippet?.description,
                publishedAt = item.snippet?.publishedAt,
                channelTitle = item.snippet?.channelTitle,
                thumbnails = item.snippet?.thumbnails?.toThumbnails() ?: mutableListOf(),
                videos = videos.toMutableList()
            )
        )
    }
}
