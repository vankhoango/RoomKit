package net.khoango.roomkit.processor.common

import com.google.devtools.ksp.symbol.KSFunctionDeclaration
import com.google.devtools.ksp.symbol.KSValueParameter
import com.google.devtools.ksp.symbol.Modifier

/** Shared predicates; callers retain their own diagnostic codes and validation order. */
internal object MethodValidator {
    private val identifier = Regex("[A-Za-z_][A-Za-z0-9_]*")
    private val keywords = setOf(
        "as", "break", "class", "continue", "do", "else", "false", "for", "fun",
        "if", "in", "interface", "is", "null", "object", "package", "return",
        "super", "this", "throw", "true", "try", "typealias", "typeof", "val",
        "var", "when", "while",
    )

    fun isGeneric(method: KSFunctionDeclaration): Boolean = method.typeParameters.isNotEmpty()

    fun isSupportedDeclaration(method: KSFunctionDeclaration): Boolean =
        method.isAbstract && !isGeneric(method) && method.extensionReceiver == null

    fun isSuspend(method: KSFunctionDeclaration): Boolean = Modifier.SUSPEND in method.modifiers

    fun hasParameterCount(method: KSFunctionDeclaration, count: Int): Boolean =
        method.parameters.size == count

    fun isSuspendWithParameterCount(method: KSFunctionDeclaration, count: Int): Boolean =
        isSuspend(method) && hasParameterCount(method, count)

    fun hasCompatibleExecutionMode(isFlow: Boolean, isSuspend: Boolean): Boolean =
        isFlow != isSuspend

    fun isOrdinaryParameter(parameter: KSValueParameter, name: String): Boolean =
        identifier.matches(name) && name !in keywords && !name.all { it == '_' } && !parameter.isVararg
}
