package com.pgworks.praanfit

import org.springframework.web.util.HtmlUtils
import com.pgworks.praanfit.db.table.Thumbnail
import com.pgworks.praanfit.db.table.Video
import com.pgworks.praanfit.model.search.Thumbnails
import com.pgworks.praanfit.model.search.YoutubeSearchResult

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
            title = item.snippet?.title?.unescapeHtml(),
            description = item.snippet?.description?.unescapeHtml(),
            publishedAt = item.snippet?.publishedAt,
            channelTitle = item.snippet?.channelTitle?.unescapeHtml(),
            liveBroadcastContent = item.snippet?.liveBroadcastContent,
            thumbnails = item.snippet?.thumbnails?.toThumbnails() ?: mutableListOf()
        )
    } ?: emptyList()
}

// The search endpoint returns text HTML-escaped, e.g. &quot; for a quote mark.
private fun String.unescapeHtml(): String = HtmlUtils.htmlUnescape(this)
