package net.khoango.roomkit.processor.query

import com.google.devtools.ksp.processing.KSPLogger
import net.khoango.roomkit.processor.common.DiagnosticCode
import net.khoango.roomkit.processor.common.roomKitError
import com.google.devtools.ksp.symbol.*
import net.khoango.roomkit.processor.common.*
import net.khoango.roomkit.processor.dao.DaoParameterModel
import net.khoango.roomkit.processor.entity.EntityResolver

internal data class WhereModel(val sql: String, val parameters: List<DaoParameterModel>)

internal class WhereResolver(
    private val logger: KSPLogger,
    private val entityResolver: EntityResolver = EntityResolver(),
) {
    private fun operator(value: Any?): String? {
        val name = when (value) {
            is KSType -> value.declaration.simpleName.asString()
            is KSDeclaration -> value.simpleName.asString()
            is KSName -> value.asString()
            is Enum<*> -> value.name
            is String -> value
            else -> return null
        }
        return when (name.substringAfterLast('.')) {
            "EQUAL" -> "="
            "NOT_EQUAL" -> "!="
            "GREATER_THAN" -> ">"
            "GREATER_THAN_OR_EQUAL" -> ">="
            "LESS_THAN" -> "<"
            "LESS_THAN_OR_EQUAL" -> "<="
            "LIKE" -> "LIKE"
            else -> null
        }
    }

    fun resolve(
        method: KSFunctionDeclaration,
        entity: KSClassDeclaration,
        args: Map<String, Any?>,
        label: String,
        allowEmpty: Boolean = false,
    ): WhereModel? {
        fun fail(code: DiagnosticCode, message: String): WhereModel? {
            logger.roomKitError(code, "$label $message", method)
            return null
        }
        val property = args["property"] as? String ?: return fail(DiagnosticCode.WHERE_RESOLVER_01, "requires a property.")
        val extras = (args["and"] as? List<*>).orEmpty()
        if (property.isEmpty() && allowEmpty) {
            if (extras.isNotEmpty() || method.parameters.isNotEmpty() ||
                (args["operator"] != null && operator(args["operator"]) != "=")) {
                return fail(DiagnosticCode.WHERE_RESOLVER_02, "unfiltered queries require no conditions or parameters.")
            }
            return WhereModel("", emptyList())
        }
        val conditions = mutableListOf(args)
        for (extra in (args["and"] as? List<*>).orEmpty()) {
            val annotation = extra as? KSAnnotation ?: return fail(DiagnosticCode.WHERE_RESOLVER_03, "invalid AND condition.")
            conditions.add(annotation.argumentsByName())
        }
        if (conditions.size != method.parameters.size) {
            return fail(DiagnosticCode.WHERE_RESOLVER_04, "requires one parameter per condition, in condition order.")
        }
        val clauses = mutableListOf<String>()
        val parameters = mutableListOf<DaoParameterModel>()
        for ((index, condition) in conditions.withIndex()) {
            val property = condition["property"] as? String ?: return fail(DiagnosticCode.WHERE_RESOLVER_05, "requires a property.")
            val column = entityResolver.resolveColumn(entity, property)
                ?: return fail(DiagnosticCode.WHERE_RESOLVER_06, "unknown or unsupported property '$property'.")
            val op = if (condition["operator"] == null) "=" else operator(condition["operator"])
                ?: return fail(DiagnosticCode.WHERE_RESOLVER_07, "unsupported operator: ${condition["operator"]} (representation: ${condition["operator"]?.javaClass?.name}).")
            val parameter = method.parameters[index]
            val name = parameter.name?.asString() ?: return fail(DiagnosticCode.WHERE_RESOLVER_08, "requires named parameters.")
            if (!name.matches(Regex("[A-Za-z_][A-Za-z0-9_]*")) || name.all { it == '_' } ||
                name in setOf("as", "break", "class", "continue", "do", "else", "false", "for", "fun", "if", "in", "interface", "is", "null", "object", "package", "return", "super", "this", "throw", "true", "try", "typealias", "typeof", "val", "var", "when", "while") || parameter.isVararg) {
                return fail(DiagnosticCode.WHERE_RESOLVER_09, "requires ordinary non-vararg parameter names.")
            }
            val type = parameter.type.resolve()
            val propertyType = entity.getAllProperties().singleOrNull { it.simpleName.asString() == property }
                ?.type?.resolve() ?: return fail(DiagnosticCode.WHERE_RESOLVER_10, "cannot resolve property type.")
            if (type.nullability != Nullability.NOT_NULL || type.makeNotNullable() != propertyType.makeNotNullable()) {
                return fail(DiagnosticCode.WHERE_RESOLVER_11, "parameter '$name' must be non-null and match property '$property' type.")
            }
            if (op == "LIKE" && type.declaration.qualifiedName?.asString() != "kotlin.String") {
                return fail(DiagnosticCode.WHERE_RESOLVER_12, "LIKE requires a String property and parameter.")
            }
            if ('`' in column.columnName) return fail(DiagnosticCode.WHERE_RESOLVER_13, "unsupported column identifier.")
            clauses.add("`${column.columnName}` $op :$name")
            parameters.add(DaoParameterModel(name, type.toKotlinTypeName()))
        }
        return WhereModel(" WHERE " + clauses.joinToString(" AND "), parameters)
    }
}
