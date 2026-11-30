package net.khoango.roomkit

/** Selects every row from the entity table inferred from the method return type. */
@Target(AnnotationTarget.FUNCTION)
@Retention(AnnotationRetention.BINARY)
public annotation class SelectAll
