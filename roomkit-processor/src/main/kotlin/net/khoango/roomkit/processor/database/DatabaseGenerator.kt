package net.khoango.roomkit.processor.database

import com.google.devtools.ksp.containingFile
import com.google.devtools.ksp.processing.CodeGenerator
import com.google.devtools.ksp.processing.Dependencies
import com.google.devtools.ksp.processing.KSPLogger
import com.google.devtools.ksp.symbol.KSClassDeclaration

internal class DatabaseGenerator(
    private val codeGenerator: CodeGenerator,
    private val logger: KSPLogger,
) {
    fun generate(
        database: KSClassDeclaration,
        model: DatabaseModel,
    ) {
        val sourceFile = requireNotNull(database.containingFile)

        val content = buildString {
            if (model.packageName.isNotEmpty()) {
                appendLine("package ${model.packageName}")
                appendLine()
            }

            appendLine("@androidx.room3.Database(")
            appendLine("    entities = [")

            model.entities.forEach { entity ->
                appendLine("        $entity::class,")
            }

            appendLine("    ],")
            appendLine("    version = ${model.version},")
            appendLine("    exportSchema = ${model.exportSchema},")
            appendLine(")")
            appendLine(
                "public abstract class ${model.generatedName} : " +
                        "${model.qualifiedName}() {"
            )

            model.daoAccessors.forEach { accessor ->
                appendLine(
                    "    public abstract override fun " +
                            "${accessor.name}(): " +
                            accessor.generatedReturnType
                )
            }

            appendLine("}")
        }

        codeGenerator.createNewFile(
            dependencies = Dependencies(
                aggregating = true,
                sourceFile,
            ),
            packageName = model.packageName,
            fileName = model.generatedName,
            extensionName = "kt",
        ).bufferedWriter(Charsets.UTF_8).use { writer ->
            writer.write(content)
        }

        logger.info(
            "RoomKit generated database: " +
                    model.generatedName,
            database,
        )
    }
}
