package net.khoango.roomkit

@Target(AnnotationTarget.FUNCTION)
@Retention(AnnotationRetention.BINARY)
@MustBeDocumented
public annotation class SelectAll(
    val orderBy: String = "",
    val descending: Boolean = false,
    val limit: Int = -1,
    val sort: Array<SortCondition> = [],
)
