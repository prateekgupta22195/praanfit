package com.pgworks.praanfit.model.playlistItems

import com.pgworks.praanfit.model.search.Thumbnails

data class YoutubePlaylistItemsResult(
    val items: List<PlaylistVideoItem>? = null
)

data class PlaylistVideoItem(
    val snippet: PlaylistVideoSnippet
)

data class PlaylistVideoSnippet(
    val title: String = "",
    val description: String = "",
    val publishedAt: String = "",
    val channelTitle: String = "",
    val thumbnails: Thumbnails? = null,
    val resourceId: ResourceId = ResourceId()
)

data class ResourceId(
    val videoId: String = ""
)
