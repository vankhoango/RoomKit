package net.khoango.roomkit

/** An additional AND condition bound to the next method parameter. */
@Retention(AnnotationRetention.BINARY)
@Target(AnnotationTarget.ANNOTATION_CLASS)
public annotation class WhereCondition(
    val property: String,
    val operator: WhereOperator = WhereOperator.EQUAL,
    /** Constant predicate literal; omitted values bind a method parameter. */
    val value: String = "\u0000",
)
