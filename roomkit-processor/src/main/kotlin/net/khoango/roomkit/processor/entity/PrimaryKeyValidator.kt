package net.khoango.roomkit.processor.entity

import com.google.devtools.ksp.symbol.KSClassDeclaration
import com.google.devtools.ksp.symbol.KSType
import com.google.devtools.ksp.symbol.Nullability

/** Shared primary-key type checks. Callers retain diagnostic codes and ordering. */
internal object PrimaryKeyValidator {
    fun resolveKeyType(entity: KSClassDeclaration, propertyName: String): KSType? =
        entity.getAllProperties()
            .singleOrNull { it.simpleName.asString() == propertyName }
            ?.type?.resolve()

    fun matchesParameterType(parameterType: KSType, keyType: KSType): Boolean =
        parameterType.nullability == Nullability.NOT_NULL &&
            parameterType.makeNotNullable() == keyType.makeNotNullable()
}
