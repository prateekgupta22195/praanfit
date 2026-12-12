package com.pgworks.pranfit.db.repo

import com.pgworks.pranfit.db.table.PlayList
import com.pgworks.pranfit.db.table.PlaylistLite
import org.springframework.data.repository.CrudRepository
import org.springframework.stereotype.Repository

@Repository
interface PlayListRepository : CrudRepository<PlayList, String> {
    fun findBy(): List<PlaylistLite>
    fun findPlayListById(id: String): PlayList?
}
