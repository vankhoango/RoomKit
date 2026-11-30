package net.khoango.roomkit

import kotlin.reflect.KClass

/** Checks whether at least one row matches, optionally filtered by AND conditions.
 * Supports suspend Boolean and non-suspend Flow<Boolean> results.
 * An empty property means no filtering and requires zero parameters.
 */
@Target(AnnotationTarget.FUNCTION)
@Retention(AnnotationRetention.BINARY)
@MustBeDocumented
public annotation class Exists(
    val entity: KClass<*>,
    val property: String = "",
    val operator: WhereOperator = WhereOperator.EQUAL,
    val and: Array<WhereCondition> = [],
)
