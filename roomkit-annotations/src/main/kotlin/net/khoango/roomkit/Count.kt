package net.khoango.roomkit

import kotlin.reflect.KClass

/** Counts rows in a Room entity table, optionally filtered by AND conditions.
 * Supports suspend Long and non-suspend Flow<Long> results.
 * An empty property means no filtering and requires zero parameters.
 */
@Target(AnnotationTarget.FUNCTION)
@Retention(AnnotationRetention.BINARY)
@MustBeDocumented
public annotation class Count(
    val entity: KClass<*>,
    val property: String = "",
    val operator: WhereOperator = WhereOperator.EQUAL,
    val and: Array<WhereCondition> = [],
)
