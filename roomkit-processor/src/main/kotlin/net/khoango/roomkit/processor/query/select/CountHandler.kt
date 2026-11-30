package net.khoango.roomkit.processor.query.select

import com.google.devtools.ksp.processing.KSPLogger
import com.google.devtools.ksp.symbol.*
import net.khoango.roomkit.processor.common.*
import net.khoango.roomkit.processor.dao.DaoMethodModel
import net.khoango.roomkit.processor.entity.EntityResolver
import net.khoango.roomkit.processor.query.QueryHandler
import net.khoango.roomkit.processor.query.WhereResolver

internal class CountHandler(
    private val logger: KSPLogger,
    private val entityResolver: EntityResolver = EntityResolver(),
) : QueryHandler {
    override val annotationName = AnnotationNames.COUNT

    override fun analyze(method: KSFunctionDeclaration): DaoMethodModel? {
        fun fail(message: String): DaoMethodModel? {
            logger.error("@Count $message", method)
            return null
        }
        if (!method.isAbstract || method.typeParameters.isNotEmpty() || method.extensionReceiver != null)
            return fail("requires an abstract, non-generic, non-extension method.")
        val result = method.returnType?.resolve() ?: return fail("requires a return type.")
        val isFlow = result.declaration.qualifiedName?.asString() == "kotlinx.coroutines.flow.Flow"
        val isSuspend = Modifier.SUSPEND in method.modifiers
        val scalar = if (isFlow) result.arguments.singleOrNull()?.type?.resolve()
            ?: return fail("requires Flow<Long>.") else result
        if (isFlow == isSuspend || result.nullability != Nullability.NOT_NULL ||
            scalar.nullability != Nullability.NOT_NULL || scalar.declaration.qualifiedName?.asString() != "kotlin.Long")
            return fail("requires suspend Long or non-suspend Flow<Long>.")
        val args = method.findAnnotation(annotationName)?.argumentsByName()
            ?: return fail("cannot read annotation.")
        val entity = (args["entity"] as? KSType)?.declaration as? KSClassDeclaration
            ?: return fail("requires an entity class.")
        if (!entityResolver.isEntity(entity)) return fail("requires a Room entity.")
        val table = entityResolver.resolveTableName(entity)
        if ('`' in table) return fail("unsupported table identifier.")
        val where = WhereResolver(logger, entityResolver).resolve(method, entity, args, "@Count", allowEmpty = true)
            ?: return null
        return DaoMethodModel(method.simpleName.asString(), result.toKotlinTypeName(),
            "SELECT COUNT(*) FROM `$table`" + where.sql, isSuspend, where.parameters)
    }
}
