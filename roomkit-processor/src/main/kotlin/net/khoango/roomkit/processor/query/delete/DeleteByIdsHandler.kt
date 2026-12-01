package net.khoango.roomkit.processor.query.delete

import net.khoango.roomkit.processor.common.MethodValidator
import com.google.devtools.ksp.processing.KSPLogger
import net.khoango.roomkit.processor.common.DiagnosticCode
import net.khoango.roomkit.processor.common.roomKitError
import com.google.devtools.ksp.symbol.*
import net.khoango.roomkit.processor.common.*
import net.khoango.roomkit.processor.dao.DaoMethodModel
import net.khoango.roomkit.processor.dao.DaoParameterModel
import net.khoango.roomkit.processor.entity.CollectionParameterValidator
import net.khoango.roomkit.processor.entity.EntityResolver
import net.khoango.roomkit.processor.entity.PrimaryKeyValidator
import net.khoango.roomkit.processor.query.QueryHandler

internal class DeleteByIdsHandler(
    private val logger: KSPLogger,
    private val entityResolver: EntityResolver = EntityResolver(),
) : QueryHandler {
    override val annotationName = AnnotationNames.DELETE_BY_IDS

    override fun analyze(method: KSFunctionDeclaration): DaoMethodModel? {
        fun fail(code: DiagnosticCode, message: String): DaoMethodModel? {
            logger.roomKitError(code, "@DeleteByIds $message", method)
            return null
        }
        if (!MethodValidator.isSupportedDeclaration(method))
            return fail(DiagnosticCode.DELETE_BY_IDS_HANDLER_01, "requires an abstract, non-generic, non-extension method.")
        if (!MethodValidator.isSuspendWithParameterCount(method, 1))
            return fail(DiagnosticCode.DELETE_BY_IDS_HANDLER_02, "requires a suspend method with exactly one parameter.")
        val result = method.returnType?.resolve() ?: return fail(DiagnosticCode.DELETE_BY_IDS_HANDLER_03, "requires a return type.")
        if (result.nullability != Nullability.NOT_NULL ||
            result.declaration.qualifiedName?.asString() !in setOf("kotlin.Int", "kotlin.Unit"))
            return fail(DiagnosticCode.DELETE_BY_IDS_HANDLER_04, "requires Int or Unit return type.")
        val args = method.findAnnotation(annotationName)?.argumentsByName()
            ?: return fail(DiagnosticCode.DELETE_BY_IDS_HANDLER_05, "cannot read annotation.")
        val entity = (args["entity"] as? KSType)?.declaration as? KSClassDeclaration
            ?: return fail(DiagnosticCode.DELETE_BY_IDS_HANDLER_06, "requires an entity class.")
        if (!entityResolver.isEntity(entity)) return fail(DiagnosticCode.DELETE_BY_IDS_HANDLER_07, "requires a Room entity.")
        val key = entityResolver.resolvePrimaryKey(entity)
            ?: return fail(DiagnosticCode.DELETE_BY_IDS_HANDLER_08, "requires exactly one supported non-embedded primary key.")
        val parameter = method.parameters.singleOrNull()
            ?: return fail(DiagnosticCode.DELETE_BY_IDS_HANDLER_09, "requires exactly one parameter.")
        val name = parameter.name?.asString()
            ?: return fail(DiagnosticCode.DELETE_BY_IDS_HANDLER_10, "requires a named parameter.")
        if (!MethodValidator.isOrdinaryParameter(parameter, name)) {
            return fail(DiagnosticCode.DELETE_BY_IDS_HANDLER_11, "requires an ordinary non-vararg parameter name.")
        }
        val parameterType = parameter.type.resolve()
        val keyType = PrimaryKeyValidator.resolveKeyType(entity, key.propertyName) ?: return fail(DiagnosticCode.DELETE_BY_IDS_HANDLER_12, "cannot resolve primary key type.")
        val elementType = CollectionParameterValidator.elementType(parameterType)
            ?: return fail(DiagnosticCode.DELETE_BY_IDS_HANDLER_15, "requires a non-null List, Set or Collection of non-null elements.")
        if (!PrimaryKeyValidator.matchesParameterType(elementType, keyType)) {
            return fail(DiagnosticCode.DELETE_BY_IDS_HANDLER_13, "collection element type must match the primary key type and be non-null.")
        }
        val table = entityResolver.resolveTableName(entity)
        if ('`' in table || '`' in key.columnName) {
            return fail(DiagnosticCode.DELETE_BY_IDS_HANDLER_14, "does not support identifiers containing backticks.")
        }
        return DaoMethodModel(
            name = method.simpleName.asString(),
            returnType = result.toKotlinTypeName(),
            query = "DELETE FROM `$table` WHERE `${key.columnName}` IN (:$name)",
            isSuspend = true,
            parameters = listOf(DaoParameterModel(name, parameterType.toKotlinTypeName())),
        )
    }
}
