package com.pgworks.praanfit.db.table

import jakarta.persistence.CascadeType
import jakarta.persistence.Column
import jakarta.persistence.Entity
import jakarta.persistence.Id
import jakarta.persistence.OneToMany

@Entity
class Video(
    @Id
    var id: String = "",

    var title: String? = null,

    @Column(columnDefinition = "text")
    var description: String? = null,

    var publishedAt: String? = null,

    var channelTitle: String? = null,

    var liveBroadcastContent: String? = null,

    @OneToMany(cascade = [CascadeType.ALL])
    var thumbnails: MutableList<Thumbnail> = mutableListOf()
)
