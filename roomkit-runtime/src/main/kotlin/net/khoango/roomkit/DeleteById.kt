package net.khoango.roomkit

import kotlin.reflect.KClass

/** Deletes a row by its single primary key.
 * Supports single-parameter suspend methods returning Int or Unit.
 */
@Target(AnnotationTarget.FUNCTION)
@Retention(AnnotationRetention.BINARY)
@MustBeDocumented
public annotation class DeleteById(val entity: KClass<*>)
