package net.khoango.roomkit

public enum class WhereOperator {
    EQUAL, NOT_EQUAL, GREATER_THAN, GREATER_THAN_OR_EQUAL,
    LESS_THAN, LESS_THAN_OR_EQUAL, LIKE,
    IN,
    /** Empty collections match every row; use care with deletion queries. */
    NOT_IN,
    IS_NULL,
    IS_NOT_NULL,
}
