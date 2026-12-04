package net.khoango.roomkit

/** Selects at most one row. Without sorting, row selection is unspecified. */
// OR alternatives follow the primary AND group; parameters bind primary, AND, then OR.
@Target(AnnotationTarget.FUNCTION)
@Retention(AnnotationRetention.BINARY)
@MustBeDocumented
public annotation class SelectOne(
    val property: String = "",
    val operator: WhereOperator = WhereOperator.EQUAL,
    val and: Array<WhereCondition> = [],
    val orderBy: String = "",
    val descending: Boolean = false,
    val or: Array<WhereCondition> = [],
    val sort: Array<SortCondition> = [],
    /** Constant predicate literal; omitted values bind a method parameter. */
    val value: String = "\u0000",
)
