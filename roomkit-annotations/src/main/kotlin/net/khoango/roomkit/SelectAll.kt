package net.khoango.roomkit

/**
 * Selects records from the entity table inferred
 * from the annotated function's return type.
 *
 * @property orderBy The entity column used for sorting.
 * An empty value disables sorting.
 *
 * @property descending Whether to sort in descending order.
 * Only applicable when orderBy is specified.
 *
 * @property limit The maximum number of records to return.
 * A value of -1 disables the limit.
 */
@Target(AnnotationTarget.FUNCTION)
@Retention(AnnotationRetention.BINARY)
@MustBeDocumented
public annotation class SelectAll(
    val orderBy: String = "",
    val descending: Boolean = false,
    val limit: Int = -1,
)