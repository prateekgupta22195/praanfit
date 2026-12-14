package com.pgworks.praanfit.model.playlist

import com.pgworks.praanfit.model.search.Thumbnails

data class PlaylistDetailResult(
    val items: List<PlaylistItem>? = null
)

data class PlaylistItem(
    val id: String? = null,
    val snippet: PlaylistSnippet? = null
)

data class PlaylistSnippet(
    val title: String? = null,
    val description: String? = null,
    val publishedAt: String? = null,
    val channelTitle: String? = null,
    val thumbnails: Thumbnails? = null
)
