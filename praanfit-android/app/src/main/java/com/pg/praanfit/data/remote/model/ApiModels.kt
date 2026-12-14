package com.pg.praanfit.data.remote.model

data class ThumbnailDto(
    val id: Long? = null,
    val type: String = "",
    val width: Int = 0,
    val height: Int = 0,
    val url: String = ""
)

data class VideoDto(
    val id: String = "",
    val title: String? = null,
    val description: String? = null,
    val publishedAt: String? = null,
    val channelTitle: String? = null,
    val liveBroadcastContent: String? = null,
    val thumbnails: List<ThumbnailDto> = emptyList()
) {
    fun bestThumbnailUrl(): String =
        thumbnails.maxByOrNull { it.width }?.url ?: ""
}

data class PlaylistDto(
    val id: String = "",
    val title: String? = null,
    val description: String? = null,
    val publishedAt: String? = null,
    val channelTitle: String? = null,
    val thumbnails: List<ThumbnailDto> = emptyList(),
    val videos: List<VideoDto>? = null
) {
    fun bestThumbnailUrl(): String =
        thumbnails.maxByOrNull { it.width }?.url ?: ""
}
