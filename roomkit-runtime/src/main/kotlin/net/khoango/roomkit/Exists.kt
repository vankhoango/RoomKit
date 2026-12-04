package net.khoango.roomkit

import kotlin.reflect.KClass

/** Checks whether at least one row matches, optionally filtered by AND/OR conditions.
 * Supports suspend Boolean and non-suspend Flow<Boolean> results.
 * An empty property means no filtering and requires zero parameters.
 */
// OR alternatives follow the primary AND group; parameters bind primary, AND, then OR.
@Target(AnnotationTarget.FUNCTION)
@Retention(AnnotationRetention.BINARY)
@MustBeDocumented
public annotation class Exists(
    val entity: KClass<*>,
    val property: String = "",
    val operator: WhereOperator = WhereOperator.EQUAL,
    val and: Array<WhereCondition> = [],
    val or: Array<WhereCondition> = [],
    /** Constant predicate literal; omitted values bind a method parameter. */
    val value: String = "\u0000",
)
