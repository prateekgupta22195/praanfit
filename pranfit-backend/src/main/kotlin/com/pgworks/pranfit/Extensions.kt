package com.pgworks.pranfit

import com.pgworks.pranfit.db.table.Thumbnail
import com.pgworks.pranfit.db.table.Video
import com.pgworks.pranfit.model.search.Thumbnails
import com.pgworks.pranfit.model.search.YoutubeSearchResult

fun Thumbnails.toThumbnails(): MutableList<Thumbnail> {
    val list = mutableListOf<Thumbnail>()
    default?.let { list.add(Thumbnail("small", it.width ?: 0, it.height ?: 0, it.url ?: "")) }
    medium?.let { list.add(Thumbnail("medium", it.width ?: 0, it.height ?: 0, it.url ?: "")) }
    high?.let { list.add(Thumbnail("large", it.width ?: 0, it.height ?: 0, it.url ?: "")) }
    return list
}

fun YoutubeSearchResult.toVideos(): List<Video> {
    return items?.mapNotNull { item ->
        val videoId = item.id?.videoId ?: return@mapNotNull null
        Video(
            id = videoId,
            title = item.snippet?.title,
            description = item.snippet?.description,
            publishedAt = item.snippet?.publishedAt,
            channelTitle = item.snippet?.channelTitle,
            liveBroadcastContent = item.snippet?.liveBroadcastContent,
            thumbnails = item.snippet?.thumbnails?.toThumbnails() ?: mutableListOf()
        )
    } ?: emptyList()
}
