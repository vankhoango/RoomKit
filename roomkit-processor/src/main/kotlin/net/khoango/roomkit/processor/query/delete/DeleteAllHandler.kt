package net.khoango.roomkit.processor.query.delete

import com.google.devtools.ksp.processing.KSPLogger
import net.khoango.roomkit.processor.common.DiagnosticCode
import net.khoango.roomkit.processor.common.roomKitError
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
        fun fail(code: DiagnosticCode, message: String): DaoMethodModel? {
            logger.roomKitError(code, "@DeleteAll $message", method)
            return null
        }
        if (!method.isAbstract || method.typeParameters.isNotEmpty() || method.extensionReceiver != null)
            return fail(DiagnosticCode.DELETE_ALL_HANDLER_01, "requires an abstract, non-generic, non-extension method.")
        if (Modifier.SUSPEND !in method.modifiers || method.parameters.isNotEmpty())
            return fail(DiagnosticCode.DELETE_ALL_HANDLER_02, "requires a parameterless suspend method.")
        val result = method.returnType?.resolve() ?: return fail(DiagnosticCode.DELETE_ALL_HANDLER_03, "requires a return type.")
        if (result.nullability != Nullability.NOT_NULL ||
            result.declaration.qualifiedName?.asString() !in setOf("kotlin.Int", "kotlin.Unit"))
            return fail(DiagnosticCode.DELETE_ALL_HANDLER_04, "requires Int or Unit return type.")
        val args = method.findAnnotation(annotationName)?.argumentsByName()
            ?: return fail(DiagnosticCode.DELETE_ALL_HANDLER_05, "cannot read annotation.")
        val entity = (args["entity"] as? KSType)?.declaration as? KSClassDeclaration
            ?: return fail(DiagnosticCode.DELETE_ALL_HANDLER_06, "requires an entity class.")
        if (!entityResolver.isEntity(entity)) return fail(DiagnosticCode.DELETE_ALL_HANDLER_07, "requires a Room entity.")
        val table = entityResolver.resolveTableName(entity)
        if ('`' in table) return fail(DiagnosticCode.DELETE_ALL_HANDLER_08, "unsupported table identifier.")
        return DaoMethodModel(method.simpleName.asString(), result.toKotlinTypeName(),
            "DELETE FROM `$table`", true)
    }
}
