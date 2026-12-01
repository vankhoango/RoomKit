package net.khoango.roomkit.processor.query.select

import com.google.devtools.ksp.processing.KSPLogger
import net.khoango.roomkit.processor.common.DiagnosticCode
import net.khoango.roomkit.processor.common.roomKitError
import com.google.devtools.ksp.symbol.KSClassDeclaration
import com.google.devtools.ksp.symbol.KSFunctionDeclaration
import com.google.devtools.ksp.symbol.Modifier
import com.google.devtools.ksp.symbol.Nullability
import net.khoango.roomkit.processor.common.AnnotationNames
import net.khoango.roomkit.processor.common.toKotlinTypeName
import net.khoango.roomkit.processor.dao.DaoMethodModel
import net.khoango.roomkit.processor.dao.DaoParameterModel
import net.khoango.roomkit.processor.entity.EntityResolver
import net.khoango.roomkit.processor.query.QueryHandler

internal class SelectByIdHandler(
    private val logger: KSPLogger,
    private val entityResolver: EntityResolver = EntityResolver(),
) : QueryHandler {
    override val annotationName = AnnotationNames.SELECT_BY_ID

    override fun analyze(method: KSFunctionDeclaration): DaoMethodModel? {
        fun fail(code: DiagnosticCode, message: String): DaoMethodModel? {
            logger.roomKitError(code, "@SelectById $message", method)
            return null
        }
        if (method.typeParameters.isNotEmpty() || method.extensionReceiver != null ||
            !method.isAbstract) {
            return fail(DiagnosticCode.SELECT_BY_ID_HANDLER_01, "requires an abstract, non-generic, non-extension method.")
        }
        val returnType = method.returnType?.resolve()
            ?: return fail(DiagnosticCode.SELECT_BY_ID_HANDLER_02, "requires a return type.")
        val entityType = entityResolver.extractSingleEntityType(returnType)
            ?: return fail(DiagnosticCode.SELECT_BY_ID_HANDLER_03, "requires Entity? or Flow<Entity?>.")
        val entity = entityType.declaration as? KSClassDeclaration
            ?: return fail(DiagnosticCode.SELECT_BY_ID_HANDLER_04, "requires a Room entity.")
        val isFlow = returnType.declaration.qualifiedName?.asString() == "kotlinx.coroutines.flow.Flow"
        val isSuspend = Modifier.SUSPEND in method.modifiers
        if (isFlow == isSuspend) {
            return fail(DiagnosticCode.SELECT_BY_ID_HANDLER_05, "requires suspend for a one-time query and non-suspend for Flow.")
        }
        val key = entityResolver.resolvePrimaryKey(entity)
            ?: return fail(DiagnosticCode.SELECT_BY_ID_HANDLER_06, "requires exactly one supported non-embedded primary key.")
        val parameter = method.parameters.singleOrNull()
            ?: return fail(DiagnosticCode.SELECT_BY_ID_HANDLER_07, "requires exactly one parameter.")
        val name = parameter.name?.asString()
            ?: return fail(DiagnosticCode.SELECT_BY_ID_HANDLER_08, "requires a named parameter.")
        if (!name.matches(Regex("[A-Za-z_][A-Za-z0-9_]*")) ||
            name in setOf("as", "break", "class", "continue", "do", "else", "false", "for", "fun", "if", "in", "interface", "is", "null", "object", "package", "return", "super", "this", "throw", "true", "try", "typealias", "typeof", "val", "var", "when", "while") ||
            name.all { it == '_' } || parameter.isVararg) {
            return fail(DiagnosticCode.SELECT_BY_ID_HANDLER_09, "requires an ordinary non-vararg parameter name.")
        }
        val parameterType = parameter.type.resolve()
        val keyType = entity.getAllProperties()
            .singleOrNull { it.simpleName.asString() == key.propertyName }
            ?.type?.resolve() ?: return fail(DiagnosticCode.SELECT_BY_ID_HANDLER_10, "cannot resolve primary key type.")
        if (parameterType.nullability != Nullability.NOT_NULL ||
            parameterType.makeNotNullable() != keyType.makeNotNullable()) {
            return fail(DiagnosticCode.SELECT_BY_ID_HANDLER_11, "parameter type must match the primary key type and be non-null.")
        }
        val table = entityResolver.resolveTableName(entity)
        if ('`' in table || '`' in key.columnName) {
            return fail(DiagnosticCode.SELECT_BY_ID_HANDLER_12, "does not support identifiers containing backticks.")
        }
        return DaoMethodModel(
            name = method.simpleName.asString(),
            returnType = returnType.toKotlinTypeName(),
            query = "SELECT * FROM `$table` WHERE `${key.columnName}` = :$name",
            isSuspend = isSuspend,
            parameters = listOf(DaoParameterModel(name, parameterType.toKotlinTypeName())),
        )
    }
}
