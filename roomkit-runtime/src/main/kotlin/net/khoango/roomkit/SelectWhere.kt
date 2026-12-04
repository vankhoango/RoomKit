package net.khoango.roomkit

/** Filters persisted properties. Conditions bind to parameters in declaration order. */
// OR alternatives follow the primary AND group; parameters bind primary, AND, then OR.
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
    val or: Array<WhereCondition> = [],
    val sort: Array<SortCondition> = [],
    val offset: Int = 0,
    val paginated: Boolean = false,
    /** Constant predicate literal; omitted values bind a method parameter. */
    val value: String = "\u0000",
)
