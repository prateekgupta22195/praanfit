package com.pgworks.praanfit.db.repo

import com.pgworks.praanfit.db.table.Video
import org.springframework.data.jpa.repository.JpaRepository
import org.springframework.stereotype.Repository

@Repository
interface VideoRepository : JpaRepository<Video, String> {
    fun findVideoById(id: String): Video?
}
