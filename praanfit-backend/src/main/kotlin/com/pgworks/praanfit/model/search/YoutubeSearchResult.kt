package com.pgworks.praanfit.model.search

data class YoutubeSearchResult(
    val items: List<Item>? = null
)

data class Item(
    val id: Id? = null,
    val snippet: Snippet? = null
)

data class Id(
    val kind: String? = null,
    val videoId: String? = null
)

data class Snippet(
    val publishedAt: String? = null,
    val title: String? = null,
    val description: String? = null,
    val channelTitle: String? = null,
    val liveBroadcastContent: String? = null,
    val thumbnails: Thumbnails? = null
)

data class Thumbnails(
    val default: ThumbnailSize? = null,
    val medium: ThumbnailSize? = null,
    val high: ThumbnailSize? = null
)

data class ThumbnailSize(
    val url: String? = null,
    val width: Int? = null,
    val height: Int? = null
)
