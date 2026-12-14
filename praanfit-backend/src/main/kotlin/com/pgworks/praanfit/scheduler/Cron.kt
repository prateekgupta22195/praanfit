package com.pgworks.praanfit.scheduler

import com.pgworks.praanfit.config.YoutubeConfig
import com.pgworks.praanfit.db.WebService
import com.pgworks.praanfit.db.repo.PlayListRepository
import com.pgworks.praanfit.db.repo.VideoRepository
import com.pgworks.praanfit.db.table.PlayList
import com.pgworks.praanfit.db.table.Video
import com.pgworks.praanfit.toThumbnails
import com.pgworks.praanfit.toVideos
import org.slf4j.LoggerFactory
import org.springframework.scheduling.annotation.Scheduled
import org.springframework.stereotype.Component

@Component
class Cron(
    private val videoRepository: VideoRepository,
    private val playlistRepository: PlayListRepository,
    private val youtubeConfig: YoutubeConfig
) {
    private val logger = LoggerFactory.getLogger(javaClass)

    @Scheduled(fixedRate = 24 * 60 * 60 * 1000)
    fun fetchLatestVideos() {
        if (youtubeConfig.apiKey.isBlank()) {
            logger.warn("YouTube API key not configured, skipping video fetch")
            return
        }
        try {
            logger.info("Fetching latest videos...")
            for (channelId in youtubeConfig.channelIds) {
                if (channelId.isBlank()) continue
                val result = WebService.getService().getVideosByChannelID(
                    "snippet,id", 50, youtubeConfig.apiKey, channelId, "date"
                ).execute().body()

                result?.let { videoRepository.saveAll(it.toVideos()) }
            }
            logger.info("Video fetch complete")
        } catch (e: Exception) {
            logger.error("Error fetching videos", e)
        }
    }

    @Scheduled(initialDelay = 5000, fixedRate = Long.MAX_VALUE)
    fun fetchPlaylists() {
        if (youtubeConfig.apiKey.isBlank() || youtubeConfig.playlistIds.isBlank()) {
            logger.warn("YouTube config not set, skipping playlist fetch")
            return
        }
        try {
            logger.info("Fetching playlists...")
            val playlistResult = WebService.getService().getPlayListDetail(
                "snippet,id", 50, youtubeConfig.apiKey, youtubeConfig.playlistIds
            ).execute().body()

            playlistResult?.items?.forEach { item ->
                val playlistId = item.id ?: return@forEach
                val videos = mutableListOf<Video>()

                val playListVideos = WebService.getService().getVideosByPlayList(
                    "snippet,id", 50, youtubeConfig.apiKey, playlistId
                ).execute().body()

                playListVideos?.items?.forEach { pv ->
                    videos.add(
                        Video(
                            id = pv.snippet.resourceId.videoId,
                            title = pv.snippet.title,
                            description = pv.snippet.description,
                            publishedAt = pv.snippet.publishedAt,
                            channelTitle = pv.snippet.channelTitle,
                            thumbnails = pv.snippet.thumbnails?.toThumbnails() ?: mutableListOf()
                        )
                    )
                }

                val playlist = PlayList(
                    id = playlistId,
                    title = item.snippet?.title,
                    description = item.snippet?.description,
                    publishedAt = item.snippet?.publishedAt,
                    channelTitle = item.snippet?.channelTitle,
                    thumbnails = item.snippet?.thumbnails?.toThumbnails() ?: mutableListOf(),
                    videos = videos
                )
                playlistRepository.save(playlist)
            }
            logger.info("Playlist fetch complete")
        } catch (e: Exception) {
            logger.error("Error fetching playlists", e)
        }
    }
}
