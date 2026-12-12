package com.pgworks.pranfit.db.repo

import com.pgworks.pranfit.db.table.Video
import org.springframework.data.repository.PagingAndSortingRepository
import org.springframework.stereotype.Repository

@Repository
interface VideoRepository : PagingAndSortingRepository<Video, String> {
    fun findVideoById(id: String): Video?
}
