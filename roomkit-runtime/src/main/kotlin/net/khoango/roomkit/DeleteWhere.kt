package net.khoango.roomkit

import kotlin.reflect.KClass

/** Deletes matching rows. Conditions bind parameters in declaration order.
 * Requires a non-empty property and a suspend method returning Int or Unit.
 */
// OR alternatives follow the primary AND group; parameters bind primary, AND, then OR.
@Target(AnnotationTarget.FUNCTION)
@Retention(AnnotationRetention.BINARY)
@MustBeDocumented
public annotation class DeleteWhere(
    val entity: KClass<*>,
    val property: String,
    val operator: WhereOperator = WhereOperator.EQUAL,
    val and: Array<WhereCondition> = [],
    val or: Array<WhereCondition> = [],
    /** Constant predicate literal; omitted values bind a method parameter. */
    val value: String = "\u0000",
)
