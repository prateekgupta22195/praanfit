package com.pgworks.praanfit.db.table

import jakarta.persistence.Entity
import jakarta.persistence.GeneratedValue
import jakarta.persistence.GenerationType
import jakarta.persistence.Id

@Entity
class Thumbnail(
    var type: String = "",
    var width: Int = 0,
    var height: Int = 0,
    var url: String = ""
) {
    @Id
    @GeneratedValue(strategy = GenerationType.AUTO)
    var id: Long? = null
}
