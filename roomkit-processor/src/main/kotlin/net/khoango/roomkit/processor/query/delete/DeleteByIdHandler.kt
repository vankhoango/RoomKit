package net.khoango.roomkit.processor.query.delete

import net.khoango.roomkit.processor.common.MethodValidator
import com.google.devtools.ksp.processing.KSPLogger
import net.khoango.roomkit.processor.common.DiagnosticCode
import net.khoango.roomkit.processor.common.roomKitError
import com.google.devtools.ksp.symbol.*
import net.khoango.roomkit.processor.common.*
import net.khoango.roomkit.processor.dao.DaoMethodModel
import net.khoango.roomkit.processor.dao.DaoParameterModel
import net.khoango.roomkit.processor.entity.EntityResolver
import net.khoango.roomkit.processor.entity.PrimaryKeyValidator
import net.khoango.roomkit.processor.query.QueryHandler

internal class DeleteByIdHandler(
    private val logger: KSPLogger,
    private val entityResolver: EntityResolver = EntityResolver(),
) : QueryHandler {
    override val annotationName = AnnotationNames.DELETE_BY_ID

    override fun analyze(method: KSFunctionDeclaration): DaoMethodModel? {
        fun fail(code: DiagnosticCode, message: String): DaoMethodModel? {
            logger.roomKitError(code, "@DeleteById $message", method)
            return null
        }
        if (!MethodValidator.isSupportedDeclaration(method))
            return fail(DiagnosticCode.DELETE_BY_ID_HANDLER_01, "requires an abstract, non-generic, non-extension method.")
        if (!MethodValidator.isSuspend(method) || method.parameters.isEmpty())
            return fail(DiagnosticCode.DELETE_BY_ID_HANDLER_02, "requires a suspend method with at least one parameter.")
        val result = method.returnType?.resolve() ?: return fail(DiagnosticCode.DELETE_BY_ID_HANDLER_03, "requires a return type.")
        if (result.nullability != Nullability.NOT_NULL ||
            result.declaration.qualifiedName?.asString() !in setOf("kotlin.Int", "kotlin.Unit"))
            return fail(DiagnosticCode.DELETE_BY_ID_HANDLER_04, "requires Int or Unit return type.")
        val args = method.findAnnotation(annotationName)?.argumentsByName()
            ?: return fail(DiagnosticCode.DELETE_BY_ID_HANDLER_05, "cannot read annotation.")
        val entity = (args["entity"] as? KSType)?.declaration as? KSClassDeclaration
            ?: return fail(DiagnosticCode.DELETE_BY_ID_HANDLER_06, "requires an entity class.")
        if (!entityResolver.isEntity(entity)) return fail(DiagnosticCode.DELETE_BY_ID_HANDLER_07, "requires a Room entity.")
        val keys = entityResolver.resolvePrimaryKeys(entity)
            ?: return fail(DiagnosticCode.DELETE_BY_ID_HANDLER_08, "requires supported non-embedded primary keys.")
        if (method.parameters.size != keys.size)
            return fail(DiagnosticCode.DELETE_BY_ID_HANDLER_09, "requires one parameter per primary key column in declared order.")
        val table = entityResolver.resolveTableName(entity)
        if ('`' in table || keys.any { '`' in it.columnName })
            return fail(DiagnosticCode.DELETE_BY_ID_HANDLER_14, "does not support identifiers containing backticks.")
        val parameters = mutableListOf<DaoParameterModel>()
        val clauses = mutableListOf<String>()
        for ((key, parameter) in keys.zip(method.parameters)) {
            val name = parameter.name?.asString()
                ?: return fail(DiagnosticCode.DELETE_BY_ID_HANDLER_10, "requires a named parameter.")
            if (!MethodValidator.isOrdinaryParameter(parameter, name))
                return fail(DiagnosticCode.DELETE_BY_ID_HANDLER_11, "requires an ordinary non-vararg parameter name.")
            val parameterType = parameter.type.resolve()
            val keyType = PrimaryKeyValidator.resolveKeyType(entity, key.propertyName)
                ?: return fail(DiagnosticCode.DELETE_BY_ID_HANDLER_12, "cannot resolve primary key type.")
            if (!PrimaryKeyValidator.matchesParameterType(parameterType, keyType))
                return fail(DiagnosticCode.DELETE_BY_ID_HANDLER_13, "parameter type must match the primary key type and be non-null.")
            parameters += DaoParameterModel(name, parameterType.toKotlinTypeName())
            clauses += "`${key.columnName}` = :$name"
        }
        val where = clauses.joinToString(" AND ")
        return DaoMethodModel(
            name = method.simpleName.asString(),
            returnType = result.toKotlinTypeName(),
            query = "DELETE FROM `$table` WHERE $where",
            isSuspend = true,
            parameters = parameters,
        )
    }
}
