package net.khoango.roomkit.processor.common

import com.google.devtools.ksp.symbol.KSAnnotated
import com.google.devtools.ksp.symbol.KSAnnotation
import com.google.devtools.ksp.symbol.KSType
import com.google.devtools.ksp.symbol.Nullability
import com.google.devtools.ksp.symbol.Variance

/**
 * Finds an annotation by its fully qualified name.
 */
internal fun KSAnnotated.findAnnotation(
    qualifiedName: String,
): KSAnnotation? =
    annotations.firstOrNull {
        it.annotationType.resolve()
            .declaration.qualifiedName?.asString() == qualifiedName
    }

/**
 * Checks whether this symbol has the specified annotation.
 */
internal fun KSAnnotated.hasAnnotation(
    qualifiedName: String,
): Boolean = findAnnotation(qualifiedName) != null

/**
 * Returns annotation arguments indexed by their parameter names.
 */
internal fun KSAnnotation.argumentsByName(): Map<String, Any?> =
    arguments.mapNotNull { argument ->
        val name = argument.name?.asString()
            ?: return@mapNotNull null

        name to argument.value
    }.toMap()

/**
 * Converts a KSP type into a fully qualified Kotlin type name,
 * preserving generic arguments, variance and nullability.
 */
internal fun KSType.toKotlinTypeName(): String {
    val qualifiedName = declaration.qualifiedName?.asString()
        ?: declaration.simpleName.asString()

    val typeArguments = if (arguments.isEmpty()) {
        ""
    } else {
        arguments.joinToString(
            separator = ", ",
            prefix = "<",
            postfix = ">",
        ) { argument ->
            val argumentType = argument.type

            if (
                argument.variance == Variance.STAR ||
                argumentType == null
            ) {
                "*"
            } else {
                val typeName = argumentType.resolve()
                    .toKotlinTypeName()

                when (argument.variance) {
                    Variance.COVARIANT -> "out $typeName"
                    Variance.CONTRAVARIANT -> "in $typeName"
                    else -> typeName
                }
            }
        }
    }

    val nullableSuffix = if (
        nullability == Nullability.NULLABLE
    ) {
        "?"
    } else {
        ""
    }

    return "$qualifiedName$typeArguments$nullableSuffix"
}