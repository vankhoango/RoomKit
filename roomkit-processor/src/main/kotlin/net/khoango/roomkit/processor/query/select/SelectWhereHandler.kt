package net.khoango.roomkit.processor.query.select

import com.google.devtools.ksp.processing.KSPLogger
import com.google.devtools.ksp.symbol.*
import net.khoango.roomkit.processor.common.*
import net.khoango.roomkit.processor.dao.DaoMethodModel
import net.khoango.roomkit.processor.dao.DaoParameterModel
import net.khoango.roomkit.processor.entity.EntityResolver
import net.khoango.roomkit.processor.query.QueryHandler

internal class SelectWhereHandler(
    private val logger: KSPLogger,
    private val entityResolver: EntityResolver = EntityResolver(),
) : QueryHandler {
    override val annotationName = AnnotationNames.SELECT_WHERE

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

    override fun analyze(method: KSFunctionDeclaration): DaoMethodModel? {
        fun fail(message: String): DaoMethodModel? {
            logger.error("@SelectWhere $message", method)
            return null
        }
        if (!method.isAbstract || method.typeParameters.isNotEmpty() ||
            method.extensionReceiver != null) {
            return fail("requires an abstract, non-generic, non-extension method.")
        }
        val ref = method.returnType ?: return fail("requires a return type.")
        val result = ref.resolve()
        val isFlow = result.declaration.qualifiedName?.asString() == "kotlinx.coroutines.flow.Flow"
        val isSuspend = Modifier.SUSPEND in method.modifiers
        val list = if (isFlow) result.arguments.singleOrNull()?.type?.resolve()
            ?: return fail("requires Flow<List<Entity>>.") else result
        val entityType = entityResolver.extractEntityType(ref)
            ?: return fail("requires List<Entity> or Flow<List<Entity>>.")
        if (result.nullability != Nullability.NOT_NULL || list.nullability != Nullability.NOT_NULL ||
            entityType.nullability != Nullability.NOT_NULL || isFlow == isSuspend) {
            return fail("requires non-null lists and entities, suspend for lists and non-suspend for Flow.")
        }
        val entity = entityType.declaration as? KSClassDeclaration
            ?: return fail("requires a Room entity.")
        if (!entityResolver.isEntity(entity)) return fail("requires a Room entity.")
        val args = method.findAnnotation(annotationName)?.argumentsByName()
            ?: return fail("cannot read annotation.")
        val conditions = mutableListOf(args)
        for (extra in (args["and"] as? List<*>).orEmpty()) {
            val annotation = extra as? KSAnnotation ?: return fail("invalid AND condition.")
            conditions.add(annotation.argumentsByName())
        }
        if (conditions.size != method.parameters.size) {
            return fail("requires one parameter per condition, in condition order.")
        }
        val clauses = mutableListOf<String>()
        val parameters = mutableListOf<DaoParameterModel>()
        for ((index, condition) in conditions.withIndex()) {
            val property = condition["property"] as? String ?: return fail("requires a property.")
            val column = entityResolver.resolveColumn(entity, property)
                ?: return fail("unknown or unsupported property '$property'.")
            val op = if (condition["operator"] == null) "=" else operator(condition["operator"])
                ?: return fail("unsupported operator: ${condition["operator"]} (representation: ${condition["operator"]?.javaClass?.name}).")
            val parameter = method.parameters[index]
            val name = parameter.name?.asString() ?: return fail("requires named parameters.")
            if (!name.matches(Regex("[A-Za-z_][A-Za-z0-9_]*")) || name.all { it == '_' } ||
                name in setOf("as", "break", "class", "continue", "do", "else", "false", "for", "fun", "if", "in", "interface", "is", "null", "object", "package", "return", "super", "this", "throw", "true", "try", "typealias", "typeof", "val", "var", "when", "while") || parameter.isVararg) {
                return fail("requires ordinary non-vararg parameter names.")
            }
            val type = parameter.type.resolve()
            val propertyType = entity.getAllProperties().singleOrNull { it.simpleName.asString() == property }
                ?.type?.resolve() ?: return fail("cannot resolve property type.")
            if (type.nullability != Nullability.NOT_NULL || type.makeNotNullable() != propertyType.makeNotNullable()) {
                return fail("parameter '$name' must be non-null and match property '$property' type.")
            }
            if (op == "LIKE" && type.declaration.qualifiedName?.asString() != "kotlin.String") {
                return fail("LIKE requires a String property and parameter.")
            }
            if ('`' in column.columnName) return fail("unsupported column identifier.")
            clauses.add("`${column.columnName}` $op :$name")
            parameters.add(DaoParameterModel(name, type.toKotlinTypeName()))
        }
        val order = args["orderBy"] as? String ?: ""
        val descending = args["descending"] as? Boolean ?: false
        val limit = args["limit"] as? Int ?: -1
        if (limit < -1 || (descending && order.isEmpty())) return fail("invalid sorting or limit options.")
        val sort = if (order.isNotEmpty()) entityResolver.resolveColumn(entity, order)
            ?: return fail("unknown or unsupported sorting property '$order'.") else null
        val table = entityResolver.resolveTableName(entity)
        if ('`' in table || (sort != null && '`' in sort.columnName)) return fail("unsupported SQL identifier.")
        val query = buildString {
            append("SELECT * FROM `$table` WHERE ")
            append(clauses.joinToString(" AND "))
            if (sort != null) {
                append(" ORDER BY `${sort.columnName}`")
                append(if (descending) " DESC" else " ASC")
            }
            if (limit >= 0) append(" LIMIT $limit")
        }
        return DaoMethodModel(method.simpleName.asString(), result.toKotlinTypeName(), query, isSuspend, parameters)
    }
}
