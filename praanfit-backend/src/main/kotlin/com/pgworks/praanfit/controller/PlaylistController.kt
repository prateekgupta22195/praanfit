package com.pgworks.praanfit.controller

import com.pgworks.praanfit.db.repo.PlayListRepository
import com.pgworks.praanfit.db.table.PlayList
import com.pgworks.praanfit.db.table.PlaylistLite
import org.slf4j.LoggerFactory
import org.springframework.web.bind.annotation.GetMapping
import org.springframework.web.bind.annotation.RequestMapping
import org.springframework.web.bind.annotation.RequestParam
import org.springframework.web.bind.annotation.RestController

@RestController
@RequestMapping("/playlists")
class PlaylistController(
    private val playListRepository: PlayListRepository
) {
    private val logger = LoggerFactory.getLogger(javaClass)

    @GetMapping("/all")
    fun getAllPlaylists(): List<PlaylistLite> {
        logger.info("GET /playlists/all")
        return playListRepository.findBy()
    }

    @GetMapping(params = ["id"])
    fun getPlaylist(@RequestParam("id") playListId: String): PlayList? {
        return playListRepository.findPlayListById(playListId)
    }
}
