package net.khoango.roomkit.processor.query

import com.google.devtools.ksp.processing.KSPLogger
import com.google.devtools.ksp.symbol.KSAnnotation
import com.google.devtools.ksp.symbol.KSClassDeclaration
import com.google.devtools.ksp.symbol.KSFunctionDeclaration
import net.khoango.roomkit.processor.common.*
import net.khoango.roomkit.processor.entity.EntityResolver

internal class SortResolver(private val logger: KSPLogger, private val entityResolver: EntityResolver) {
    fun resolve(method: KSFunctionDeclaration, entity: KSClassDeclaration, args: Map<String, Any?>,
        label: String, unknownLegacy: DiagnosticCode, invalidLegacy: DiagnosticCode,
        identifierLegacy: DiagnosticCode): String? {
        fun fail(code: DiagnosticCode, message: String): String? {
            logger.roomKitError(code, "$label $message", method)
            return null
        }
        val order = args["orderBy"] as? String ?: ""
        val descending = args["descending"] as? Boolean ?: false
        val sorts = (args["sort"] as? List<*>).orEmpty()
        if (sorts.isNotEmpty() && (order.isNotEmpty() || descending))
            return fail(DiagnosticCode.SORT_RESOLVER_01, "cannot combine sort with orderBy or descending.")
        if (descending && order.isEmpty()) return fail(invalidLegacy, "descending requires orderBy.")
        val conditions = if (sorts.isEmpty()) {
            if (order.isEmpty()) return ""
            listOf(order to descending)
        } else sorts.map { item ->
            val values = (item as? KSAnnotation)?.argumentsByName()
                ?: return fail(DiagnosticCode.SORT_RESOLVER_02, "invalid sort condition.")
            val property = values["property"] as? String
                ?: return fail(DiagnosticCode.SORT_RESOLVER_02, "missing sort property.")
            property to (values["descending"] as? Boolean ?: false)
        }
        val seen = mutableSetOf<String>()
        val clauses = conditions.map { (property, desc) ->
            val column = entityResolver.resolveColumn(entity, property)
                ?: return fail(if (sorts.isEmpty()) unknownLegacy else DiagnosticCode.SORT_RESOLVER_02, "unknown sorting property '$property'.")
            if ('`' in column.columnName) return fail(identifierLegacy, "unsupported SQL identifier.")
            if (!seen.add(column.columnName.lowercase())) return fail(DiagnosticCode.SORT_RESOLVER_03, "duplicate sorting column.")
            "`${column.columnName}` " + if (desc) "DESC" else "ASC"
        }
        return clauses.joinToString(", ", " ORDER BY ")
    }
}
