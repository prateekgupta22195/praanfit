package com.pgworks.praanfit.controller

import com.pgworks.praanfit.db.repo.VideoRepository
import com.pgworks.praanfit.db.table.Video
import org.slf4j.LoggerFactory
import org.springframework.data.domain.PageRequest
import org.springframework.data.domain.Sort
import org.springframework.web.bind.annotation.GetMapping
import org.springframework.web.bind.annotation.RequestMapping
import org.springframework.web.bind.annotation.RequestParam
import org.springframework.web.bind.annotation.RestController

@RestController
@RequestMapping("/videos")
class VideoController(
    private val videoRepository: VideoRepository
) {
    private val logger = LoggerFactory.getLogger(javaClass)

    @GetMapping("/all")
    fun getAllVideos(): List<Video> {
        logger.info("GET /videos/all")
        return videoRepository.findAll().toList()
    }

    @GetMapping(params = ["page", "size"])
    fun findPaginated(
        @RequestParam("page") page: Int,
        @RequestParam("size") size: Int
    ): List<Video?> {
        val pageable = PageRequest.of(page, size, Sort.by("publishedAt").descending())
        return videoRepository.findAll(pageable).content
    }
}
