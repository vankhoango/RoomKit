package net.khoango.roomkit.processor.entity

import com.google.devtools.ksp.symbol.KSClassDeclaration
import com.google.devtools.ksp.symbol.KSType
import com.google.devtools.ksp.symbol.Nullability
import com.google.devtools.ksp.symbol.Modifier
import com.google.devtools.ksp.symbol.KSTypeReference
import net.khoango.roomkit.processor.common.AnnotationNames
import net.khoango.roomkit.processor.common.argumentsByName
import net.khoango.roomkit.processor.common.findAnnotation
import net.khoango.roomkit.processor.common.hasAnnotation

/**
 * Resolves Room entity types and their database metadata.
 */
internal class EntityResolver {

    /**
     * Extracts the element type from List<T>, MutableList<T>,
     * Flow<List<T>> or Flow<MutableList<T>>.
     *
     * The extracted type is not necessarily a Room entity.
     */
    fun extractEntityType(
        returnTypeReference: KSTypeReference,
    ): KSType? {
        val returnType = returnTypeReference.resolve()

        val listType = when (returnType.declaration.qualifiedName?.asString()) {
            "kotlin.collections.List",
            "kotlin.collections.MutableList" -> returnType

            "kotlinx.coroutines.flow.Flow" -> {
                val flowValueType = returnType.arguments
                    .singleOrNull()?.type?.resolve()
                    ?: return null

                val flowValueName = flowValueType.declaration
                    .qualifiedName?.asString()

                if (
                    flowValueName != "kotlin.collections.List" &&
                    flowValueName != "kotlin.collections.MutableList"
                ) {
                    return null
                }

                flowValueType
            }

            else -> return null
        }

        return listType.arguments.singleOrNull()?.type?.resolve()
    }

    /**
     * Checks whether a declaration is annotated with Room's @Entity.
     */
    fun isEntity(declaration: KSClassDeclaration): Boolean =
        declaration.hasAnnotation(AnnotationNames.ROOM_ENTITY)

    /**
     * Resolves the table name of a Room entity.
     *
     * Uses @Entity(tableName = "...") when specified,
     * otherwise falls back to the entity's simple class name.
     */
    fun resolveTableName(entity: KSClassDeclaration): String {
        val annotation = entity.findAnnotation(
            AnnotationNames.ROOM_ENTITY,
        )

        val tableName = annotation?.argumentsByName()
            ?.get("tableName") as? String

        return tableName?.takeIf { it.isNotBlank() }
            ?: entity.simpleName.asString()
    }
    /**
     * Resolves ordinary, non-embedded entity properties.
     * Room remains responsible for validating the actual persisted schema.
     */
    fun resolveColumns(entity: KSClassDeclaration): List<EntityColumnModel> {
        val ignored = (entity.findAnnotation(AnnotationNames.ROOM_ENTITY)
            ?.argumentsByName()?.get("ignoredColumns") as? List<*>)
            .orEmpty().filterIsInstance<String>().toSet()

        return entity.getAllProperties().mapNotNull { property ->
            val propertyName = property.simpleName.asString()
            if (property.hasAnnotation(AnnotationNames.ROOM_IGNORE) ||
                property.hasAnnotation(AnnotationNames.ROOM_EMBEDDED) ||
                property.hasAnnotation(AnnotationNames.ROOM_RELATION) ||
                Modifier.JAVA_TRANSIENT in property.modifiers ||
                property.extensionReceiver != null ||
                !property.hasBackingField
            ) {
                return@mapNotNull null
            }

            val explicitName = property.findAnnotation(AnnotationNames.ROOM_COLUMN_INFO)
                ?.argumentsByName()?.get("name") as? String
            val columnName = explicitName?.takeUnless { it == "[field-name]" }
                ?: propertyName

            if (propertyName in ignored || columnName in ignored) {
                return@mapNotNull null
            }

            EntityColumnModel(propertyName, columnName)
        }.toList()
    }

    /** Resolves an exact Kotlin property name, rejecting ambiguous matches. */
    fun resolveColumn(
        entity: KSClassDeclaration,
        propertyName: String,
    ): EntityColumnModel? = resolveColumns(entity)
        .singleOrNull { it.propertyName == propertyName }
    /** Resolves a nullable entity or Flow of a nullable entity. */
    fun extractSingleEntityType(returnType: KSType): KSType? {
        val type = if (returnType.declaration.qualifiedName?.asString() ==
            "kotlinx.coroutines.flow.Flow") {
            if (returnType.nullability != Nullability.NOT_NULL) return null
            returnType.arguments.singleOrNull()?.type?.resolve() ?: return null
        } else returnType
        if (type.nullability != Nullability.NULLABLE) return null
        val declaration = type.declaration as? KSClassDeclaration ?: return null
        return type.takeIf { isEntity(declaration) }
    }

    /** Single-key operations deliberately reject composite keys. */
    fun resolvePrimaryKey(entity: KSClassDeclaration): EntityColumnModel? =
        resolvePrimaryKeys(entity)?.singleOrNull()

    /** Resolves all key columns in the declared Room primaryKeys order. */
    fun resolvePrimaryKeys(entity: KSClassDeclaration): List<EntityColumnModel>? {
        val columns = resolveColumns(entity)
        val declaredKeys = (entity.findAnnotation(AnnotationNames.ROOM_ENTITY)
            ?.argumentsByName()?.get("primaryKeys") as? List<*>).orEmpty()
        if (declaredKeys.isNotEmpty()) {
            val names = declaredKeys.map { it as? String ?: return null }
            if (names.distinct().size != names.size) return null
            return names.map { name ->
                columns.singleOrNull { it.columnName == name } ?: return null
            }
        }
        val property = entity.getAllProperties()
            .filter { it.hasAnnotation(AnnotationNames.ROOM_PRIMARY_KEY) }
            .toList().singleOrNull() ?: return null
        return listOf(columns.singleOrNull { it.propertyName == property.simpleName.asString() } ?: return null)
    }
}
