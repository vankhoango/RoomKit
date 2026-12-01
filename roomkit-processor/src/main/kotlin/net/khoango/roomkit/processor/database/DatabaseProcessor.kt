package net.khoango.roomkit.processor.database

import com.google.devtools.ksp.ApiFeatures
import com.google.devtools.ksp.processing.CodeGenerator
import com.google.devtools.ksp.processing.KSPLogger
import net.khoango.roomkit.processor.common.DiagnosticCode
import net.khoango.roomkit.processor.common.roomKitError
import com.google.devtools.ksp.processing.Resolver
import com.google.devtools.ksp.symbol.KSAnnotated
import com.google.devtools.ksp.symbol.KSClassDeclaration
import com.google.devtools.ksp.validate
import net.khoango.roomkit.processor.common.AnnotationNames

/** Coordinates discovery, analysis and generation of RoomKit databases. */
internal class DatabaseProcessor(
    codeGenerator: CodeGenerator,
    private val logger: KSPLogger,
    private val apiFeatures: ApiFeatures,
) {
    private val analyzer = DatabaseAnalyzer(logger)
    private val generator = DatabaseGenerator(codeGenerator, logger)
    private val factoryGenerator = DatabaseFactoryGenerator(codeGenerator, logger)
    private val processedDatabases = mutableSetOf<String>()

    fun process(resolver: Resolver): List<KSAnnotated> {
        val deferred = mutableListOf<KSAnnotated>()

        resolver.getSymbolsWithAnnotation(AnnotationNames.ROOMKIT_DATABASE)
            .forEach { symbol ->
                val database = symbol as? KSClassDeclaration

                if (database == null) {
                    logger.roomKitError(DiagnosticCode.DATABASE_PROCESSOR_01, "@RoomKitDatabase requires a class.",
                        symbol,
                    )
                    return@forEach
                }

                val name = database.qualifiedName?.asString()
                    ?: return@forEach

                if (name in processedDatabases) {
                    return@forEach
                }

                if (!database.validate(apiFeatures = apiFeatures)) {
                    deferred += database
                    return@forEach
                }

                val model = analyzer.analyze(database)
                    ?: return@forEach

                generator.generate(database, model)
                factoryGenerator.generate(database, model)

                processedDatabases += name

                logDatabase(database, model)
            }

        return deferred
    }

    private fun logDatabase(database: KSClassDeclaration, model: DatabaseModel) {
        logger.info(
            "RoomKit database discovered: " +
                    model.qualifiedName,
            database,
        )

        logger.info("  Entities: ${model.entities}")
        logger.info("  Version: ${model.version}")
        logger.info("  Export schema: ${model.exportSchema}")

        model.daoAccessors.forEach { accessor ->
            logger.info(
                "  DAO: ${accessor.name} -> " +
                        accessor.generatedReturnType,
            )
        }
    }
}
