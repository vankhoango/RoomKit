package net.khoango.roomkit.processor.query.select

import net.khoango.roomkit.processor.common.MethodValidator
import com.google.devtools.ksp.processing.KSPLogger
import net.khoango.roomkit.processor.common.DiagnosticCode
import net.khoango.roomkit.processor.common.roomKitError
import com.google.devtools.ksp.symbol.*
import net.khoango.roomkit.processor.common.*
import net.khoango.roomkit.processor.dao.DaoMethodModel
import net.khoango.roomkit.processor.entity.EntityResolver
import net.khoango.roomkit.processor.query.QueryHandler
import net.khoango.roomkit.processor.query.WhereResolver

internal class ExistsHandler(
    private val logger: KSPLogger,
    private val entityResolver: EntityResolver = EntityResolver(),
) : QueryHandler {
    override val annotationName = AnnotationNames.EXISTS

    override fun analyze(method: KSFunctionDeclaration): DaoMethodModel? {
        fun fail(code: DiagnosticCode, message: String): DaoMethodModel? {
            logger.roomKitError(code, "@Exists $message", method)
            return null
        }
        if (!MethodValidator.isSupportedDeclaration(method))
            return fail(DiagnosticCode.EXISTS_HANDLER_01, "requires an abstract, non-generic, non-extension method.")
        val result = method.returnType?.resolve() ?: return fail(DiagnosticCode.EXISTS_HANDLER_02, "requires a return type.")
        val isFlow = result.declaration.qualifiedName?.asString() == "kotlinx.coroutines.flow.Flow"
        val isSuspend = MethodValidator.isSuspend(method)
        val scalar = if (isFlow) result.arguments.singleOrNull()?.type?.resolve()
            ?: return fail(DiagnosticCode.EXISTS_HANDLER_03, "requires Flow<Boolean>.") else result
        if (!MethodValidator.hasCompatibleExecutionMode(isFlow, isSuspend) || result.nullability != Nullability.NOT_NULL ||
            scalar.nullability != Nullability.NOT_NULL || scalar.declaration.qualifiedName?.asString() != "kotlin.Boolean")
            return fail(DiagnosticCode.EXISTS_HANDLER_04, "requires suspend Boolean or non-suspend Flow<Boolean>.")
        val args = method.findAnnotation(annotationName)?.argumentsByName()
            ?: return fail(DiagnosticCode.EXISTS_HANDLER_05, "cannot read annotation.")
        val entity = (args["entity"] as? KSType)?.declaration as? KSClassDeclaration
            ?: return fail(DiagnosticCode.EXISTS_HANDLER_06, "requires an entity class.")
        if (!entityResolver.isEntity(entity)) return fail(DiagnosticCode.EXISTS_HANDLER_07, "requires a Room entity.")
        val table = entityResolver.resolveTableName(entity)
        if ('`' in table) return fail(DiagnosticCode.EXISTS_HANDLER_08, "unsupported table identifier.")
        val where = WhereResolver(logger, entityResolver).resolve(method, entity, args, "@Exists", allowEmpty = true)
            ?: return null
        return DaoMethodModel(method.simpleName.asString(), result.toKotlinTypeName(),
            "SELECT EXISTS(SELECT 1 FROM `$table`" + where.sql + ")", isSuspend, where.parameters)
    }
}
