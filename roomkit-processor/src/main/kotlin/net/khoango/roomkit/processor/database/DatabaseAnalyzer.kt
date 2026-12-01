package net.khoango.roomkit.processor.database

import com.google.devtools.ksp.getDeclaredFunctions
import com.google.devtools.ksp.processing.KSPLogger
import net.khoango.roomkit.processor.common.DiagnosticCode
import net.khoango.roomkit.processor.common.roomKitError
import com.google.devtools.ksp.symbol.ClassKind
import com.google.devtools.ksp.symbol.KSClassDeclaration
import com.google.devtools.ksp.symbol.KSType
import com.google.devtools.ksp.symbol.Modifier
import com.google.devtools.ksp.symbol.Nullability
import net.khoango.roomkit.processor.common.AnnotationNames
import net.khoango.roomkit.processor.common.argumentsByName
import net.khoango.roomkit.processor.common.findAnnotation
import net.khoango.roomkit.processor.common.hasAnnotation

/**
 * Extracts and validates metadata from RoomKit database declarations.
 */
internal class DatabaseAnalyzer(
    private val logger: KSPLogger,
) {

    fun analyze(
        database: KSClassDeclaration,
    ): DatabaseModel? {
        if (
            database.classKind != ClassKind.CLASS ||
            Modifier.ABSTRACT !in database.modifiers
        ) {
            logger.roomKitError(DiagnosticCode.DATABASE_ANALYZER_01, "@RoomKitDatabase requires an abstract class.",
                database,
            )
            return null
        }

        val qualifiedName = database.qualifiedName?.asString()
            ?: return null

        val annotation = database.findAnnotation(
            AnnotationNames.ROOMKIT_DATABASE,
        ) ?: return null

        val arguments = annotation.argumentsByName()

        val entities = (arguments["entities"] as? List<*>)
            .orEmpty()
            .mapNotNull {
                (it as? KSType)
                    ?.declaration
                    ?.qualifiedName
                    ?.asString()
            }

        val version = arguments["version"] as? Int ?: 0
        val exportSchema = arguments["exportSchema"] as? Boolean
            ?: true

        if (entities.isEmpty()) {
            logger.roomKitError(DiagnosticCode.DATABASE_ANALYZER_02, "@RoomKitDatabase requires at least one entity.",
                database,
            )
            return null
        }

        if (version < 1) {
            logger.roomKitError(DiagnosticCode.DATABASE_ANALYZER_03, "Database version must be greater than zero.",
                database,
            )
            return null
        }

        val daoAccessors = analyzeDaoAccessors(database)
            ?: return null

        return DatabaseModel(
            packageName = database.packageName.asString(),
            simpleName = database.simpleName.asString(),
            qualifiedName = qualifiedName,
            entities = entities,
            version = version,
            exportSchema = exportSchema,
            daoAccessors = daoAccessors,
        )
    }

    private fun analyzeDaoAccessors(
        database: KSClassDeclaration,
    ): List<DaoAccessorModel>? {
        val daoAccessors = mutableListOf<DaoAccessorModel>()

        for (function in database.getDeclaredFunctions()) {
            if (Modifier.ABSTRACT !in function.modifiers) {
                continue
            }

            val returnType = function.returnType?.resolve()
                ?: continue

            val dao = returnType.declaration
                as? KSClassDeclaration ?: continue

            if (!dao.hasAnnotation(AnnotationNames.ROOMKIT_DAO)) {
                continue
            }

            if (
                function.parameters.isNotEmpty() ||
                function.typeParameters.isNotEmpty() ||
                Modifier.SUSPEND in function.modifiers ||
                returnType.nullability == Nullability.NULLABLE
            ) {
                logger.roomKitError(DiagnosticCode.DATABASE_ANALYZER_04, "RoomKit DAO accessors must be non-suspend, " +
                        "non-generic, parameterless functions " +
                        "with non-null return types.",
                    function,
                )
                return null
            }

            val daoQualifiedName = dao.qualifiedName?.asString()
                ?: return null

            val generatedDaoName =
                "${dao.packageName.asString()}." +
                    "${dao.simpleName.asString()}_RoomKit"

            daoAccessors += DaoAccessorModel(
                name = function.simpleName.asString(),
                returnType = daoQualifiedName,
                generatedReturnType = generatedDaoName,
            )
        }

        if (daoAccessors.isEmpty()) {
            logger.roomKitError(DiagnosticCode.DATABASE_ANALYZER_05, "No RoomKit DAO accessors found.",
                database,
            )
            return null
        }

        return daoAccessors
    }
}
