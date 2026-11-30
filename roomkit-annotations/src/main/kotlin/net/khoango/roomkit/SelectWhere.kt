package net.khoango.roomkit

/** Filters persisted properties. Conditions bind to parameters in declaration order. */
@Target(AnnotationTarget.FUNCTION)
@Retention(AnnotationRetention.BINARY)
@MustBeDocumented
public annotation class SelectWhere(
    val property: String,
    val operator: WhereOperator = WhereOperator.EQUAL,
    val and: Array<WhereCondition> = [],
    val orderBy: String = "",
    val descending: Boolean = false,
    val limit: Int = -1,
)
