package net.khoango.roomkit

/** Sort by a persisted Kotlin property, in declaration order. */
@Target(AnnotationTarget.ANNOTATION_CLASS)
@Retention(AnnotationRetention.BINARY)
@MustBeDocumented
public annotation class SortCondition(val property: String, val descending: Boolean = false)
