package net.khoango.roomkit.processor.query.select

import net.khoango.roomkit.processor.common.MethodValidator
import com.google.devtools.ksp.processing.KSPLogger
import net.khoango.roomkit.processor.common.DiagnosticCode
import net.khoango.roomkit.processor.common.roomKitError
import com.google.devtools.ksp.symbol.KSClassDeclaration
import com.google.devtools.ksp.symbol.KSFunctionDeclaration
import net.khoango.roomkit.processor.common.AnnotationNames
import net.khoango.roomkit.processor.common.toKotlinTypeName
import net.khoango.roomkit.processor.dao.DaoMethodModel
import net.khoango.roomkit.processor.entity.EntityResolver
import net.khoango.roomkit.processor.query.WhereResolver
import net.khoango.roomkit.processor.common.findAnnotation
import net.khoango.roomkit.processor.common.argumentsByName
import net.khoango.roomkit.processor.query.QueryHandler

internal class SelectOneHandler(
    private val logger: KSPLogger,
    private val entityResolver: EntityResolver = EntityResolver(),
) : QueryHandler {
    override val annotationName = AnnotationNames.SELECT_ONE

    override fun analyze(method: KSFunctionDeclaration): DaoMethodModel? {
        fun fail(code: DiagnosticCode, message: String): DaoMethodModel? {
            logger.roomKitError(code, "@SelectOne $message", method)
            return null
        }
        if (!MethodValidator.isSupportedDeclaration(method)) {
            return fail(DiagnosticCode.SELECT_ONE_HANDLER_01, "requires an abstract, non-generic, non-extension method.")
        }
        val returnType = method.returnType?.resolve()
            ?: return fail(DiagnosticCode.SELECT_ONE_HANDLER_02, "requires a return type.")
        val entityType = entityResolver.extractSingleEntityType(returnType)
            ?: return fail(DiagnosticCode.SELECT_ONE_HANDLER_03, "requires Entity? or Flow<Entity?>.")
        val entity = entityType.declaration as? KSClassDeclaration
            ?: return fail(DiagnosticCode.SELECT_ONE_HANDLER_04, "requires a Room entity.")
        val isFlow = returnType.declaration.qualifiedName?.asString() == "kotlinx.coroutines.flow.Flow"
        val isSuspend = MethodValidator.isSuspend(method)
        if (!MethodValidator.hasCompatibleExecutionMode(isFlow, isSuspend)) {
            return fail(DiagnosticCode.SELECT_ONE_HANDLER_05, "requires suspend for a one-time query and non-suspend for Flow.")
        }
        val args = method.findAnnotation(annotationName)?.argumentsByName()
            ?: return fail(DiagnosticCode.SELECT_ONE_HANDLER_06, "cannot read annotation.")
        val where = WhereResolver(logger, entityResolver).resolve(method, entity, args, "@SelectOne", allowEmpty = true)
            ?: return null
        val order = args["orderBy"] as? String ?: ""
        val descending = args["descending"] as? Boolean ?: false
        if (descending && order.isEmpty()) return fail(DiagnosticCode.SELECT_ONE_HANDLER_07, "descending requires a sorting property.")
        val sort = if (order.isNotEmpty()) entityResolver.resolveColumn(entity, order)
            ?: return fail(DiagnosticCode.SELECT_ONE_HANDLER_08, "unknown or unsupported sorting property '$order'.") else null
        val table = entityResolver.resolveTableName(entity)
        if ('`' in table || (sort != null && '`' in sort.columnName)) return fail(DiagnosticCode.SELECT_ONE_HANDLER_09, "unsupported SQL identifier.")
        val query = buildString {
            append("SELECT * FROM `$table`")
            append(where.sql)
            if (sort != null) {
                append(" ORDER BY `${sort.columnName}`")
                append(if (descending) " DESC" else " ASC")
            }
            append(" LIMIT 1")
        }
        return DaoMethodModel(method.simpleName.asString(), returnType.toKotlinTypeName(), query, isSuspend, where.parameters)
    }
}
