package net.khoango.roomkit

/** Selects at most one row. Without sorting, row selection is unspecified. */
@Target(AnnotationTarget.FUNCTION)
@Retention(AnnotationRetention.BINARY)
@MustBeDocumented
public annotation class SelectOne(
    val property: String = "",
    val operator: WhereOperator = WhereOperator.EQUAL,
    val and: Array<WhereCondition> = [],
    val orderBy: String = "",
    val descending: Boolean = false,
)
