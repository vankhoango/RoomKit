package net.khoango.roomkit.processor.query.delete

import com.google.devtools.ksp.processing.KSPLogger
import com.google.devtools.ksp.symbol.*
import net.khoango.roomkit.processor.common.*
import net.khoango.roomkit.processor.dao.DaoMethodModel
import net.khoango.roomkit.processor.entity.EntityResolver
import net.khoango.roomkit.processor.query.QueryHandler

internal class DeleteAllHandler(
    private val logger: KSPLogger,
    private val entityResolver: EntityResolver = EntityResolver(),
) : QueryHandler {
    override val annotationName = AnnotationNames.DELETE_ALL

    override fun analyze(method: KSFunctionDeclaration): DaoMethodModel? {
        fun fail(message: String): DaoMethodModel? {
            logger.error("@DeleteAll $message", method)
            return null
        }
        if (!method.isAbstract || method.typeParameters.isNotEmpty() || method.extensionReceiver != null)
            return fail("requires an abstract, non-generic, non-extension method.")
        if (Modifier.SUSPEND !in method.modifiers || method.parameters.isNotEmpty())
            return fail("requires a parameterless suspend method.")
        val result = method.returnType?.resolve() ?: return fail("requires a return type.")
        if (result.nullability != Nullability.NOT_NULL ||
            result.declaration.qualifiedName?.asString() !in setOf("kotlin.Int", "kotlin.Unit"))
            return fail("requires Int or Unit return type.")
        val args = method.findAnnotation(annotationName)?.argumentsByName()
            ?: return fail("cannot read annotation.")
        val entity = (args["entity"] as? KSType)?.declaration as? KSClassDeclaration
            ?: return fail("requires an entity class.")
        if (!entityResolver.isEntity(entity)) return fail("requires a Room entity.")
        val table = entityResolver.resolveTableName(entity)
        if ('`' in table) return fail("unsupported table identifier.")
        return DaoMethodModel(method.simpleName.asString(), result.toKotlinTypeName(),
            "DELETE FROM `$table`", true)
    }
}
