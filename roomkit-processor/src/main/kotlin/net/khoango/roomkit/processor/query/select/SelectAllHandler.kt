package net.khoango.roomkit.processor.query.select

import net.khoango.roomkit.processor.common.MethodValidator
import com.google.devtools.ksp.processing.KSPLogger
import net.khoango.roomkit.processor.common.DiagnosticCode
import net.khoango.roomkit.processor.common.roomKitError
import com.google.devtools.ksp.symbol.KSClassDeclaration
import com.google.devtools.ksp.symbol.KSFunctionDeclaration
import net.khoango.roomkit.processor.common.AnnotationNames
import net.khoango.roomkit.processor.common.argumentsByName
import net.khoango.roomkit.processor.common.findAnnotation
import net.khoango.roomkit.processor.common.toKotlinTypeName
import net.khoango.roomkit.processor.dao.DaoMethodModel
import net.khoango.roomkit.processor.entity.EntityResolver
import net.khoango.roomkit.processor.query.QueryHandler

internal class SelectAllHandler(
    private val logger: KSPLogger,
    private val entityResolver: EntityResolver = EntityResolver(),
) : QueryHandler {

    override val annotationName: String = AnnotationNames.SELECT_ALL

    override fun analyze(method: KSFunctionDeclaration): DaoMethodModel? {
        if (!MethodValidator.hasParameterCount(method, 0)) {
            logger.roomKitError(DiagnosticCode.SELECT_ALL_HANDLER_01, "@SelectAll methods must not declare parameters.", method)
            return null
        }
        if (MethodValidator.isGeneric(method)) {
            logger.roomKitError(DiagnosticCode.SELECT_ALL_HANDLER_02, "Generic @SelectAll methods are not supported.", method)
            return null
        }
        val returnTypeRef = method.returnType
        if (returnTypeRef == null) {
            logger.roomKitError(DiagnosticCode.SELECT_ALL_HANDLER_03, "@SelectAll method must declare a return type.", method)
            return null
        }

        val entityType = entityResolver.extractEntityType(returnTypeRef)
        if (entityType == null) {
            logger.roomKitError(DiagnosticCode.SELECT_ALL_HANDLER_04, "Unsupported @SelectAll return type. Use List<Entity> or Flow<List<Entity>>.",
                method,
            )
            return null
        }

        val entityDeclaration = entityType.declaration as? KSClassDeclaration
        if (entityDeclaration == null || !entityResolver.isEntity(entityDeclaration)) {
            logger.roomKitError(DiagnosticCode.SELECT_ALL_HANDLER_05, "The @SelectAll element type must be annotated with androidx.room.Entity.", method)
            return null
        }

        val tableName = entityResolver.resolveTableName(entityDeclaration)
        val escapedTableName = tableName.replace("`", "``")
        val options = extractSelectAllOptions(method) ?: return null

        val orderByColumn = if (options.orderBy.isNotEmpty()) {
            entityResolver.resolveColumn(entityDeclaration, options.orderBy)
                ?: run {
                    logger.roomKitError(DiagnosticCode.SELECT_ALL_HANDLER_06, "@SelectAll orderBy '${options.orderBy}' must reference a supported persisted property of ${entityDeclaration.simpleName.asString()}.",
                        method,
                    )
                    return null
                }
        } else {
            null
        }

        val query = buildString {
            append("SELECT * FROM `$escapedTableName`")
            if (orderByColumn != null) {
                val escapedColumnName = orderByColumn.columnName.replace("`", "``")
                append(" ORDER BY `$escapedColumnName`")
                append(if (options.descending) " DESC" else " ASC")
            }
            if (options.limit >= 0) {
                append(" LIMIT ${options.limit}")
            }
        }
        val returnType = returnTypeRef.resolve().toKotlinTypeName()

        return DaoMethodModel(
            name = method.simpleName.asString(),
            returnType = returnType,
            query = query,
            isSuspend = MethodValidator.isSuspend(method),
        )
    }

    private fun extractSelectAllOptions(
        function: KSFunctionDeclaration,
    ): SelectAllOptions? {
        val annotation = function.findAnnotation(
            AnnotationNames.SELECT_ALL,
        ) ?: return null

        val arguments = annotation.argumentsByName()

        val orderBy = arguments["orderBy"] as? String ?: ""
        val descending = arguments["descending"] as? Boolean ?: false
        val limit = arguments["limit"] as? Int ?: -1

        if (limit < -1) {
            logger.roomKitError(DiagnosticCode.SELECT_ALL_HANDLER_07, "@SelectAll limit must be -1 or a non-negative integer.",
                function,
            )
            return null
        }

        if (orderBy.isNotEmpty() && orderBy.isBlank()) {
            logger.roomKitError(DiagnosticCode.SELECT_ALL_HANDLER_08, "@SelectAll orderBy must not contain only whitespace.",
                function,
            )
            return null
        }

        if (descending && orderBy.isEmpty()) {
            logger.roomKitError(DiagnosticCode.SELECT_ALL_HANDLER_09, "@SelectAll descending requires an orderBy property.",
                function,
            )
            return null
        }

        return SelectAllOptions(
            orderBy = orderBy,
            descending = descending,
            limit = limit,
        )
    }
}
