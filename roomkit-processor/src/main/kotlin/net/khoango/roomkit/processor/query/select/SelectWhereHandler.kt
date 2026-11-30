package net.khoango.roomkit.processor.query.select

import com.google.devtools.ksp.processing.KSPLogger
import com.google.devtools.ksp.symbol.*
import net.khoango.roomkit.processor.common.*
import net.khoango.roomkit.processor.dao.DaoMethodModel
import net.khoango.roomkit.processor.entity.EntityResolver
import net.khoango.roomkit.processor.query.QueryHandler
import net.khoango.roomkit.processor.query.WhereResolver

internal class SelectWhereHandler(
    private val logger: KSPLogger,
    private val entityResolver: EntityResolver = EntityResolver(),
) : QueryHandler {
    override val annotationName = AnnotationNames.SELECT_WHERE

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
        val where = WhereResolver(logger, entityResolver).resolve(method, entity, args, "@SelectWhere")
            ?: return null
        val order = args["orderBy"] as? String ?: ""
        val descending = args["descending"] as? Boolean ?: false
        val limit = args["limit"] as? Int ?: -1
        if (limit < -1 || (descending && order.isEmpty())) return fail("invalid sorting or limit options.")
        val sort = if (order.isNotEmpty()) entityResolver.resolveColumn(entity, order)
            ?: return fail("unknown or unsupported sorting property '$order'.") else null
        val table = entityResolver.resolveTableName(entity)
        if ('`' in table || (sort != null && '`' in sort.columnName)) return fail("unsupported SQL identifier.")
        val query = buildString {
            append("SELECT * FROM `$table`")
            append(where.sql)
            if (sort != null) {
                append(" ORDER BY `${sort.columnName}`")
                append(if (descending) " DESC" else " ASC")
            }
            if (limit >= 0) append(" LIMIT $limit")
        }
        return DaoMethodModel(method.simpleName.asString(), result.toKotlinTypeName(), query, isSuspend, where.parameters)
    }
}
