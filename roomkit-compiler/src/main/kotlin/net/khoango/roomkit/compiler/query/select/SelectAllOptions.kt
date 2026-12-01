package net.khoango.roomkit.compiler.query.select

internal data class SelectAllOptions(
    val orderBy: String,
    val descending: Boolean,
    val limit: Int,
)
