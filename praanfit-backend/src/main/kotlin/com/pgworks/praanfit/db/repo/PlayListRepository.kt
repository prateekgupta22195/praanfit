package com.pgworks.praanfit.db.repo

import com.pgworks.praanfit.db.table.PlayList
import com.pgworks.praanfit.db.table.PlaylistLite
import org.springframework.data.jpa.repository.JpaRepository
import org.springframework.stereotype.Repository

@Repository
interface PlayListRepository : JpaRepository<PlayList, String> {
    fun findBy(): List<PlaylistLite>
    fun findPlayListById(id: String): PlayList?
}
