package net.khoango.roomkit.processor.entity

import com.google.devtools.ksp.symbol.KSType
import com.google.devtools.ksp.symbol.Nullability
import com.google.devtools.ksp.symbol.Variance

internal object CollectionParameterValidator {
    fun elementType(type: KSType): KSType? {
        if (type.nullability != Nullability.NOT_NULL) return null
        if (type.declaration.qualifiedName?.asString() !in setOf(
                "kotlin.collections.List", "kotlin.collections.Set", "kotlin.collections.Collection"
            )) return null
        val argument = type.arguments.singleOrNull() ?: return null
        if (argument.variance == Variance.STAR || argument.variance == Variance.CONTRAVARIANT) return null
        return argument.type?.resolve()?.takeIf { it.nullability == Nullability.NOT_NULL }
    }
}
