package com.pgworks.praanfit.db.table

import jakarta.persistence.CascadeType
import jakarta.persistence.Entity
import jakarta.persistence.Id
import jakarta.persistence.OneToMany
import jakarta.persistence.Table

@Entity
@Table(name = "playlists")
class PlayList(
    @Id
    var id: String = "",

    var title: String? = null,

    var description: String? = null,

    var publishedAt: String? = null,

    var channelTitle: String? = null,

    @OneToMany(cascade = [CascadeType.ALL])
    var thumbnails: MutableList<Thumbnail> = mutableListOf(),

    @OneToMany(cascade = [CascadeType.ALL])
    var videos: MutableList<Video> = mutableListOf()
)

interface PlaylistLite {
    val id: String
    val title: String
    val description: String
    val publishedAt: String
    val channelTitle: String
    val thumbnails: List<Thumbnail>
}
