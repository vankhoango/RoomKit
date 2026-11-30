package net.khoango.roomkit.processor.common

/**
 * Converts a string into a Kotlin string literal,
 * including surrounding quotation marks.
 */
internal fun String.toKotlinStringLiteral(): String =
    "\"" + replace("\\", "\\\\")
        .replace("\"", "\\\"")
        .replace("\$", "\\\$")
        .replace("\n", "\\n") + "\""