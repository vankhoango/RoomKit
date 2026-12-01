package net.khoango.roomkit

import kotlin.reflect.KClass

/** Deletes every row in the specified entity table.
 * Supports parameterless suspend methods returning Int or Unit.
 */
@Target(AnnotationTarget.FUNCTION)
@Retention(AnnotationRetention.BINARY)
@MustBeDocumented
public annotation class DeleteAll(val entity: KClass<*>)
