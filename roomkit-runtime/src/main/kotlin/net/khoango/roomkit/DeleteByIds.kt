package net.khoango.roomkit

import kotlin.reflect.KClass

/** Deletes rows matching any supplied primary key. Empty collections delete nothing. */
@Target(AnnotationTarget.FUNCTION)
@Retention(AnnotationRetention.BINARY)
@MustBeDocumented
public annotation class DeleteByIds(val entity: KClass<*>)
