package net.khoango.roomkit.processor.query.select

import net.khoango.roomkit.processor.common.MethodValidator
import com.google.devtools.ksp.processing.KSPLogger
import net.khoango.roomkit.processor.common.DiagnosticCode
import net.khoango.roomkit.processor.common.roomKitError
import com.google.devtools.ksp.symbol.Nullability
import net.khoango.roomkit.processor.entity.CollectionParameterValidator
import com.google.devtools.ksp.symbol.KSClassDeclaration
import com.google.devtools.ksp.symbol.KSFunctionDeclaration
import net.khoango.roomkit.processor.common.AnnotationNames
import net.khoango.roomkit.processor.common.toKotlinTypeName
import net.khoango.roomkit.processor.dao.DaoMethodModel
import net.khoango.roomkit.processor.dao.DaoParameterModel
import net.khoango.roomkit.processor.entity.EntityResolver
import net.khoango.roomkit.processor.entity.PrimaryKeyValidator
import net.khoango.roomkit.processor.query.QueryHandler

internal class SelectByIdsHandler(
    private val logger: KSPLogger,
    private val entityResolver: EntityResolver = EntityResolver(),
) : QueryHandler {
    override val annotationName = AnnotationNames.SELECT_BY_IDS

    override fun analyze(method: KSFunctionDeclaration): DaoMethodModel? {
        fun fail(code: DiagnosticCode, message: String): DaoMethodModel? {
            logger.roomKitError(code, "@SelectByIds $message", method)
            return null
        }
        if (!MethodValidator.isSupportedDeclaration(method)) {
            return fail(DiagnosticCode.SELECT_BY_IDS_HANDLER_01, "requires an abstract, non-generic, non-extension method.")
        }
        val returnType = method.returnType?.resolve()
            ?: return fail(DiagnosticCode.SELECT_BY_IDS_HANDLER_02, "requires a return type.")
        val entityType = entityResolver.extractEntityType(method.returnType!!)
            ?: return fail(DiagnosticCode.SELECT_BY_IDS_HANDLER_03, "requires List<Entity> or Flow<List<Entity>>.")
        val list = if (returnType.declaration.qualifiedName?.asString() == "kotlinx.coroutines.flow.Flow")
            returnType.arguments.singleOrNull()?.type?.resolve() else returnType
        if (returnType.nullability != Nullability.NOT_NULL || list?.nullability != Nullability.NOT_NULL ||
            entityType.nullability != Nullability.NOT_NULL) {
            return fail(DiagnosticCode.SELECT_BY_IDS_HANDLER_03, "requires non-null lists and entities.")
        }
        val entity = entityType.declaration as? KSClassDeclaration
            ?: return fail(DiagnosticCode.SELECT_BY_IDS_HANDLER_04, "requires a Room entity.")
        if (!entityResolver.isEntity(entity)) return fail(DiagnosticCode.SELECT_BY_IDS_HANDLER_04, "requires a Room entity.")
        val isFlow = returnType.declaration.qualifiedName?.asString() == "kotlinx.coroutines.flow.Flow"
        val isSuspend = MethodValidator.isSuspend(method)
        if (!MethodValidator.hasCompatibleExecutionMode(isFlow, isSuspend)) {
            return fail(DiagnosticCode.SELECT_BY_IDS_HANDLER_05, "requires suspend for a one-time query and non-suspend for Flow.")
        }
        val key = entityResolver.resolvePrimaryKey(entity)
            ?: return fail(DiagnosticCode.SELECT_BY_IDS_HANDLER_06, "requires exactly one supported non-embedded primary key.")
        val parameter = method.parameters.singleOrNull()
            ?: return fail(DiagnosticCode.SELECT_BY_IDS_HANDLER_07, "requires exactly one parameter.")
        val name = parameter.name?.asString()
            ?: return fail(DiagnosticCode.SELECT_BY_IDS_HANDLER_08, "requires a named parameter.")
        if (!MethodValidator.isOrdinaryParameter(parameter, name)) {
            return fail(DiagnosticCode.SELECT_BY_IDS_HANDLER_09, "requires an ordinary non-vararg parameter name.")
        }
        val parameterType = parameter.type.resolve()
        val keyType = PrimaryKeyValidator.resolveKeyType(entity, key.propertyName) ?: return fail(DiagnosticCode.SELECT_BY_IDS_HANDLER_10, "cannot resolve primary key type.")
        val elementType = CollectionParameterValidator.elementType(parameterType)
            ?: return fail(DiagnosticCode.SELECT_BY_IDS_HANDLER_13, "requires a non-null List, Set or Collection of non-null elements.")
        if (!PrimaryKeyValidator.matchesParameterType(elementType, keyType)) {
            return fail(DiagnosticCode.SELECT_BY_IDS_HANDLER_11, "collection element type must match the primary key type and be non-null.")
        }
        val table = entityResolver.resolveTableName(entity)
        if ('`' in table || '`' in key.columnName) {
            return fail(DiagnosticCode.SELECT_BY_IDS_HANDLER_12, "does not support identifiers containing backticks.")
        }
        return DaoMethodModel(
            name = method.simpleName.asString(),
            returnType = returnType.toKotlinTypeName(),
            query = "SELECT * FROM `$table` WHERE `${key.columnName}` IN (:$name)",
            isSuspend = isSuspend,
            parameters = listOf(DaoParameterModel(name, parameterType.toKotlinTypeName())),
        )
    }
}
