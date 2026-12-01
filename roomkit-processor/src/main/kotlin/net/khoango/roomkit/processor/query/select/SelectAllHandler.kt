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
        val dynamic = method.findAnnotation(annotationName)?.argumentsByName()?.get("paginated") == true
        if (!MethodValidator.hasParameterCount(method, if (dynamic) 2 else 0)) {
            logger.roomKitError(DiagnosticCode.SELECT_ALL_HANDLER_01, "@SelectAll methods require no parameters, or two pagination parameters when paginated.", method)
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
            logger.roomKitError(DiagnosticCode.SELECT_ALL_HANDLER_05, "The @SelectAll element type must be annotated with androidx.room3.Entity.", method)
            return null
        }

        val tableName = entityResolver.resolveTableName(entityDeclaration)
        if ('`' in tableName) {
            logger.roomKitError(DiagnosticCode.SORT_RESOLVER_04, "@SelectAll unsupported SQL identifier.", method)
            return null
        }
        val args = method.findAnnotation(annotationName)?.argumentsByName() ?: return null
        extractSelectAllOptions(method) ?: return null
        val sorting = net.khoango.roomkit.processor.query.SortResolver(logger, entityResolver).resolve(method, entityDeclaration, args, "@SelectAll", DiagnosticCode.SELECT_ALL_HANDLER_06, DiagnosticCode.SELECT_ALL_HANDLER_09, DiagnosticCode.SORT_RESOLVER_04) ?: return null

        val pagination = net.khoango.roomkit.processor.query.PaginationResolver(logger).resolve(method, args, sorting, "@SelectAll", DiagnosticCode.SELECT_ALL_HANDLER_07) ?: return null
        val query = buildString {
            append("SELECT * FROM `$tableName`")
            append(sorting)
            append(pagination.sql)
        }
        val returnType = returnTypeRef.resolve().toKotlinTypeName()

        return DaoMethodModel(
            name = method.simpleName.asString(),
            returnType = returnType,
            query = query,
            isSuspend = MethodValidator.isSuspend(method),
            parameters = pagination.parameters,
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
