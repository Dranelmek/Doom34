package com.doom34.app.data.model

/** A tag from the dapi tag endpoint. `type`: 0 general, 1 artist, 3 copyright, 4 character, 5 meta. */
data class Tag(
    val id: Long,
    val name: String,
    val count: Int,
    val type: Int,
)
