package net.khoango.roomkit.processor.query

import com.google.devtools.ksp.processing.KSPLogger
import com.google.devtools.ksp.symbol.KSFunctionDeclaration
import com.google.devtools.ksp.symbol.Nullability
import net.khoango.roomkit.processor.common.*
import net.khoango.roomkit.processor.dao.DaoParameterModel

internal data class PaginationModel(val sql: String, val parameters: List<DaoParameterModel>)

internal class PaginationResolver(private val logger: KSPLogger) {
    fun resolve(method: KSFunctionDeclaration, args: Map<String, Any?>, sorting: String,
        label: String, invalidLimit: DiagnosticCode): PaginationModel? {
        fun fail(code: DiagnosticCode, message: String): PaginationModel? {
            logger.roomKitError(code, "$label $message", method)
            return null
        }
        val limit = args["limit"] as? Int ?: -1
        val offset = args["offset"] as? Int ?: 0
        val dynamic = args["paginated"] as? Boolean ?: false
        if (limit < -1) return fail(invalidLimit, "invalid limit.")
        if (offset < 0) return fail(DiagnosticCode.PAGINATION_RESOLVER_01, "offset must be non-negative.")
        if (dynamic && (limit != -1 || offset != 0)) return fail(DiagnosticCode.PAGINATION_RESOLVER_02, "dynamic pagination cannot combine with static limit or offset.")
        if (!dynamic && offset > 0 && limit == -1) return fail(DiagnosticCode.PAGINATION_RESOLVER_02, "offset requires a static limit.")
        if ((dynamic || offset > 0) && sorting.isEmpty()) return fail(DiagnosticCode.PAGINATION_RESOLVER_03, "pagination requires sorting.")
        if (!dynamic) return PaginationModel(buildString {
            if (limit >= 0) append(" LIMIT $limit")
            if (offset > 0) append(" OFFSET $offset")
        }, emptyList())
        if (method.parameters.size < 2) return fail(DiagnosticCode.PAGINATION_RESOLVER_04, "requires final limit and offset parameters.")
        val parameters = method.parameters.takeLast(2).map { parameter ->
            val name = parameter.name?.asString() ?: return fail(DiagnosticCode.PAGINATION_RESOLVER_05, "requires named pagination parameters.")
            val type = parameter.type.resolve()
            if (!MethodValidator.isOrdinaryParameter(parameter, name) || type.nullability != Nullability.NOT_NULL || type.declaration.qualifiedName?.asString() != "kotlin.Int")
                return fail(DiagnosticCode.PAGINATION_RESOLVER_05, "pagination parameters must be ordinary non-null Int parameters.")
            DaoParameterModel(name, type.toKotlinTypeName())
        }
        return PaginationModel(" LIMIT :${parameters[0].name} OFFSET :${parameters[1].name}", parameters)
    }
}
