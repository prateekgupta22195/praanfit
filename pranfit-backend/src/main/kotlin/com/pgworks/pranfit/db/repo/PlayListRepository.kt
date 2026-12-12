package com.pgworks.pranfit.db.repo

import com.pgworks.pranfit.db.table.PlayList
import com.pgworks.pranfit.db.table.PlaylistLite
import org.springframework.data.jpa.repository.JpaRepository
import org.springframework.stereotype.Repository

@Repository
interface PlayListRepository : JpaRepository<PlayList, String> {
    fun findBy(): List<PlaylistLite>
    fun findPlayListById(id: String): PlayList?
}
