package net.khoango.roomkit.processor.query.select

import com.google.devtools.ksp.processing.KSPLogger
import com.google.devtools.ksp.symbol.KSClassDeclaration
import com.google.devtools.ksp.symbol.KSFunctionDeclaration
import com.google.devtools.ksp.symbol.Modifier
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
        if (method.parameters.isNotEmpty()) {
            logger.error("@SelectAll methods must not declare parameters in Phase 1.", method)
            return null
        }
        if (method.typeParameters.isNotEmpty()) {
            logger.error("Generic @SelectAll methods are not supported.", method)
            return null
        }
        val returnTypeRef = method.returnType
        if (returnTypeRef == null) {
            logger.error("@SelectAll method must declare a return type.", method)
            return null
        }

        val entityType = entityResolver.extractEntityType(returnTypeRef)
        if (entityType == null) {
            logger.error(
                "Unsupported @SelectAll return type. Use List<Entity> or Flow<List<Entity>>.",
                method,
            )
            return null
        }

        val entityDeclaration = entityType.declaration as? KSClassDeclaration
        if (entityDeclaration == null || !entityResolver.isEntity(entityDeclaration)) {
            logger.error("The @SelectAll element type must be annotated with androidx.room.Entity.", method)
            return null
        }

        val tableName = entityResolver.resolveTableName(entityDeclaration)
        val escapedTableName = tableName.replace("`", "``")
        val options = extractSelectAllOptions(method) ?: return null

        val orderByColumn = if (options.orderBy.isNotEmpty()) {
            entityResolver.resolveColumn(entityDeclaration, options.orderBy)
                ?: run {
                    logger.error(
                        "@SelectAll orderBy '${options.orderBy}' must reference a supported persisted property of ${entityDeclaration.simpleName.asString()}.",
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
            isSuspend = Modifier.SUSPEND in method.modifiers,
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
            logger.error(
                "@SelectAll limit must be -1 or a non-negative integer.",
                function,
            )
            return null
        }

        if (orderBy.isNotEmpty() && orderBy.isBlank()) {
            logger.error(
                "@SelectAll orderBy must not contain only whitespace.",
                function,
            )
            return null
        }

        if (descending && orderBy.isEmpty()) {
            logger.error(
                "@SelectAll descending requires an orderBy property.",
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
