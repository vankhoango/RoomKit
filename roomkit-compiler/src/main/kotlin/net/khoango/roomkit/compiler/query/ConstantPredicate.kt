package net.khoango.roomkit.compiler.query

internal object ConstantPredicate {
    fun literal(value: String, type: String?, operator: String): String? {
        if (operator !in setOf("=", "!=", ">", ">=", "<", "<=", "LIKE")) return null
        if (operator == "LIKE" && type != "kotlin.String") return null
        return when (type) {
            "kotlin.Boolean" -> if (operator !in setOf("=", "!=")) null else when (value) {
                "true" -> "1"
                "false" -> "0"
                else -> null
            }
            "kotlin.String" -> if (value.any { it.isISOControl() }) null else "'" + value.replace("'", "''") + "'"
            "kotlin.Byte" -> value.toByteOrNull()?.toString()
            "kotlin.Short" -> value.toShortOrNull()?.toString()
            "kotlin.Int" -> value.toIntOrNull()?.toString()
            "kotlin.Long" -> value.toLongOrNull()?.toString()
            "kotlin.Float" -> if (decimal.matches(value)) value.toFloatOrNull()?.takeIf { it.isFinite() }?.toString() else null
            "kotlin.Double" -> if (decimal.matches(value)) value.toDoubleOrNull()?.takeIf { it.isFinite() }?.toString() else null
            else -> null
        }
    }

    private val decimal = Regex("[+-]?(?:[0-9]+(?:\\.[0-9]*)?|\\.[0-9]+)(?:[eE][+-]?[0-9]+)?")
}
