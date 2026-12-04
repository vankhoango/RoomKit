package net.khoango.roomkit.compiler.query

import net.khoango.roomkit.compiler.common.MethodValidator
import com.google.devtools.ksp.processing.KSPLogger
import net.khoango.roomkit.compiler.common.DiagnosticCode
import net.khoango.roomkit.compiler.common.roomKitError
import com.google.devtools.ksp.symbol.*
import net.khoango.roomkit.compiler.common.*
import net.khoango.roomkit.compiler.dao.DaoParameterModel
import net.khoango.roomkit.compiler.entity.EntityResolver
import net.khoango.roomkit.compiler.entity.CollectionParameterValidator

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
            "IN" -> "IN"
            "NOT_IN" -> "NOT IN"
            "IS_NULL" -> "IS NULL"
            "IS_NOT_NULL" -> "IS NOT NULL"
            else -> null
        }
    }

    fun resolve(
        method: KSFunctionDeclaration,
        entity: KSClassDeclaration,
        args: Map<String, Any?>,
        label: String,
        allowEmpty: Boolean = false,
        trailingParameters: Int = 0,
    ): WhereModel? {
        fun fail(code: DiagnosticCode, message: String): WhereModel? {
            logger.roomKitError(code, "$label $message", method)
            return null
        }
        val property = args["property"] as? String ?: return fail(DiagnosticCode.WHERE_RESOLVER_01, "requires a property.")
        val extras = (args["and"] as? List<*>).orEmpty()
        val alternatives = (args["or"] as? List<*>).orEmpty()
        fun constant(condition: Map<String, Any?>): String? =
            (condition["value"] as? String)?.takeUnless { it == "\u0000" }
        if (property.isEmpty() && allowEmpty) {
            if (constant(args) != null || extras.isNotEmpty() || alternatives.isNotEmpty() || !MethodValidator.hasParameterCount(method, 0) ||
                (args["operator"] != null && operator(args["operator"]) != "=")) {
                return fail(DiagnosticCode.WHERE_RESOLVER_02, "unfiltered queries require no conditions or parameters.")
            }
            return WhereModel("", emptyList())
        }
        val conditions = mutableListOf(args)
        for (extra in extras) {
            val annotation = extra as? KSAnnotation ?: return fail(DiagnosticCode.WHERE_RESOLVER_03, "invalid AND condition.")
            conditions.add(annotation.argumentsByName())
        }
        val andCount = conditions.size
        for (extra in alternatives) {
            val annotation = extra as? KSAnnotation ?: return fail(DiagnosticCode.WHERE_RESOLVER_03, "invalid OR condition.")
            conditions.add(annotation.argumentsByName())
        }
        val operators = conditions.map { condition ->
            if (condition["operator"] == null) "=" else operator(condition["operator"])
                ?: return fail(DiagnosticCode.WHERE_RESOLVER_07, "unsupported operator: ${condition["operator"]}.")
        }
        fun parameterless(op: String) = op == "IS NULL" || op == "IS NOT NULL"
        if (!MethodValidator.hasParameterCount(method, operators.indices.count { !parameterless(operators[it]) && constant(conditions[it]) == null } + trailingParameters)) {
            return fail(DiagnosticCode.WHERE_RESOLVER_04, "requires one parameter per parameterized condition, in condition order.")
        }
        var parameterIndex = 0
        val clauses = mutableListOf<String>()
        val parameters = mutableListOf<DaoParameterModel>()
        for ((index, condition) in conditions.withIndex()) {
            val property = condition["property"] as? String ?: return fail(DiagnosticCode.WHERE_RESOLVER_05, "requires a property.")
            val column = entityResolver.resolveColumn(entity, property)
                ?: return fail(DiagnosticCode.WHERE_RESOLVER_06, "unknown or unsupported property '$property'.")
            val op = operators[index]
            if ('`' in column.columnName) return fail(DiagnosticCode.WHERE_RESOLVER_13, "unsupported column identifier.")
            val value = constant(condition)
            if (value != null) {
                val propertyType = entity.getAllProperties().singleOrNull { it.simpleName.asString() == property }
                    ?.type?.resolve() ?: return fail(DiagnosticCode.WHERE_RESOLVER_10, "cannot resolve property type.")
                val literal = ConstantPredicate.literal(value, propertyType.declaration.qualifiedName?.asString(), op)
                    ?: return fail(DiagnosticCode.WHERE_RESOLVER_15, "invalid constant for property '$property' and operator '$op'.")
                clauses.add("`${column.columnName}` $op $literal")
                continue
            }
            if (parameterless(op)) {
                clauses.add("`${column.columnName}` $op")
                continue
            }
            val parameter = method.parameters[parameterIndex++]
            val name = parameter.name?.asString() ?: return fail(DiagnosticCode.WHERE_RESOLVER_08, "requires named parameters.")
            if (!MethodValidator.isOrdinaryParameter(parameter, name)) {
                return fail(DiagnosticCode.WHERE_RESOLVER_09, "requires ordinary non-vararg parameter names.")
            }
            val type = parameter.type.resolve()
            val propertyType = entity.getAllProperties().singleOrNull { it.simpleName.asString() == property }
                ?.type?.resolve() ?: return fail(DiagnosticCode.WHERE_RESOLVER_10, "cannot resolve property type.")
            val collectionOperator = op == "IN" || op == "NOT IN"
            val comparisonType = if (collectionOperator) {
                CollectionParameterValidator.elementType(type)
                    ?: return fail(DiagnosticCode.WHERE_RESOLVER_14, "parameter '$name' requires a non-null List, Set or Collection of non-null elements.")
            } else type
            if (comparisonType.nullability != Nullability.NOT_NULL || comparisonType.makeNotNullable() != propertyType.makeNotNullable()) {
                return fail(DiagnosticCode.WHERE_RESOLVER_11, "parameter '$name' must be non-null and match property '$property' type.")
            }
            if (op == "LIKE" && type.declaration.qualifiedName?.asString() != "kotlin.String") {
                return fail(DiagnosticCode.WHERE_RESOLVER_12, "LIKE requires a String property and parameter.")
            }
            val binding = if (collectionOperator) "(:$name)" else ":$name"
            clauses.add("`${column.columnName}` $op $binding")
            parameters.add(DaoParameterModel(name, type.toKotlinTypeName()))
        }
        val conjunction = clauses.take(andCount).joinToString(" AND ")
        val expression = if (alternatives.isEmpty()) conjunction else {
            val first = if (andCount > 1) "($conjunction)" else conjunction
            (listOf(first) + clauses.drop(andCount)).joinToString(" OR ", "(", ")")
        }
        return WhereModel(" WHERE " + expression, parameters)
    }
}
