package net.khoango.roomkit.processor.query.select

internal data class SelectAllOptions(
    val orderBy: String,
    val descending: Boolean,
    val limit: Int,
)
