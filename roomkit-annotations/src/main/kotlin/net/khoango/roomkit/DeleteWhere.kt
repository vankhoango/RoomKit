package net.khoango.roomkit

import kotlin.reflect.KClass

/** Deletes matching rows. Conditions bind parameters in declaration order.
 * Requires a non-empty property and a suspend method returning Int or Unit.
 */
@Target(AnnotationTarget.FUNCTION)
@Retention(AnnotationRetention.BINARY)
@MustBeDocumented
public annotation class DeleteWhere(
    val entity: KClass<*>,
    val property: String,
    val operator: WhereOperator = WhereOperator.EQUAL,
    val and: Array<WhereCondition> = [],
)
