package net.khoango.roomkit.processor.query.delete

import com.google.devtools.ksp.processing.KSPLogger
import net.khoango.roomkit.processor.common.DiagnosticCode
import net.khoango.roomkit.processor.common.roomKitError
import com.google.devtools.ksp.symbol.*
import net.khoango.roomkit.processor.common.*
import net.khoango.roomkit.processor.dao.DaoMethodModel
import net.khoango.roomkit.processor.dao.DaoParameterModel
import net.khoango.roomkit.processor.entity.EntityResolver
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
        if (!method.isAbstract || method.typeParameters.isNotEmpty() || method.extensionReceiver != null)
            return fail(DiagnosticCode.DELETE_BY_ID_HANDLER_01, "requires an abstract, non-generic, non-extension method.")
        if (Modifier.SUSPEND !in method.modifiers || method.parameters.size != 1)
            return fail(DiagnosticCode.DELETE_BY_ID_HANDLER_02, "requires a suspend method with exactly one parameter.")
        val result = method.returnType?.resolve() ?: return fail(DiagnosticCode.DELETE_BY_ID_HANDLER_03, "requires a return type.")
        if (result.nullability != Nullability.NOT_NULL ||
            result.declaration.qualifiedName?.asString() !in setOf("kotlin.Int", "kotlin.Unit"))
            return fail(DiagnosticCode.DELETE_BY_ID_HANDLER_04, "requires Int or Unit return type.")
        val args = method.findAnnotation(annotationName)?.argumentsByName()
            ?: return fail(DiagnosticCode.DELETE_BY_ID_HANDLER_05, "cannot read annotation.")
        val entity = (args["entity"] as? KSType)?.declaration as? KSClassDeclaration
            ?: return fail(DiagnosticCode.DELETE_BY_ID_HANDLER_06, "requires an entity class.")
        if (!entityResolver.isEntity(entity)) return fail(DiagnosticCode.DELETE_BY_ID_HANDLER_07, "requires a Room entity.")
        val key = entityResolver.resolvePrimaryKey(entity)
            ?: return fail(DiagnosticCode.DELETE_BY_ID_HANDLER_08, "requires exactly one supported non-embedded primary key.")
        val parameter = method.parameters.singleOrNull()
            ?: return fail(DiagnosticCode.DELETE_BY_ID_HANDLER_09, "requires exactly one parameter.")
        val name = parameter.name?.asString()
            ?: return fail(DiagnosticCode.DELETE_BY_ID_HANDLER_10, "requires a named parameter.")
        if (!name.matches(Regex("[A-Za-z_][A-Za-z0-9_]*")) ||
            name in setOf("as", "break", "class", "continue", "do", "else", "false", "for", "fun", "if", "in", "interface", "is", "null", "object", "package", "return", "super", "this", "throw", "true", "try", "typealias", "typeof", "val", "var", "when", "while") ||
            name.all { it == '_' } || parameter.isVararg) {
            return fail(DiagnosticCode.DELETE_BY_ID_HANDLER_11, "requires an ordinary non-vararg parameter name.")
        }
        val parameterType = parameter.type.resolve()
        val keyType = entity.getAllProperties()
            .singleOrNull { it.simpleName.asString() == key.propertyName }
            ?.type?.resolve() ?: return fail(DiagnosticCode.DELETE_BY_ID_HANDLER_12, "cannot resolve primary key type.")
        if (parameterType.nullability != Nullability.NOT_NULL ||
            parameterType.makeNotNullable() != keyType.makeNotNullable()) {
            return fail(DiagnosticCode.DELETE_BY_ID_HANDLER_13, "parameter type must match the primary key type and be non-null.")
        }
        val table = entityResolver.resolveTableName(entity)
        if ('`' in table || '`' in key.columnName) {
            return fail(DiagnosticCode.DELETE_BY_ID_HANDLER_14, "does not support identifiers containing backticks.")
        }
        return DaoMethodModel(
            name = method.simpleName.asString(),
            returnType = result.toKotlinTypeName(),
            query = "DELETE FROM `$table` WHERE `${key.columnName}` = :$name",
            isSuspend = true,
            parameters = listOf(DaoParameterModel(name, parameterType.toKotlinTypeName())),
        )
    }
}
