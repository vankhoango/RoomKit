package net.khoango.roomkit.processor.database

import com.google.devtools.ksp.containingFile
import com.google.devtools.ksp.processing.CodeGenerator
import com.google.devtools.ksp.processing.Dependencies
import com.google.devtools.ksp.processing.KSPLogger
import com.google.devtools.ksp.symbol.KSClassDeclaration

internal class DatabaseFactoryGenerator(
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

            appendLine("import android.content.Context")
            appendLine("import androidx.room.Room")
            appendLine("import androidx.room.RoomDatabase")
            appendLine()

            // Persistent database factory
            appendLine(
                "public fun ${model.factoryFunctionName}("
            )
            appendLine("    context: Context,")
            appendLine("    name: String,")
            appendLine(
                "    configure: RoomDatabase.Builder" +
                        "<${model.qualifiedName}>.() -> Unit = {},"
            )
            appendLine("): ${model.qualifiedName} {")
            appendLine("    return Room.databaseBuilder(")
            appendLine("        context,")
            appendLine(
                "        ${model.generatedName}::class.java,"
            )
            appendLine("        name,")
            appendLine("    ).let { builder ->")
            appendLine("        @Suppress(\"UNCHECKED_CAST\")")
            appendLine(
                "        val publicBuilder = builder as " +
                        "RoomDatabase.Builder<${model.qualifiedName}>"
            )
            appendLine("        publicBuilder.apply(configure).build()")
            appendLine("    }")
            appendLine("}")
            appendLine()

            // In-memory database factory
            appendLine(
                "public fun ${model.inMemoryFactoryFunctionName}("
            )
            appendLine("    context: Context,")
            appendLine(
                "    configure: RoomDatabase.Builder" +
                        "<${model.qualifiedName}>.() -> Unit = {},"
            )
            appendLine("): ${model.qualifiedName} {")
            appendLine("    return Room.inMemoryDatabaseBuilder(")
            appendLine("        context,")
            appendLine(
                "        ${model.generatedName}::class.java,"
            )
            appendLine("    ).let { builder ->")
            appendLine("        @Suppress(\"UNCHECKED_CAST\")")
            appendLine(
                "        val publicBuilder = builder as " +
                        "RoomDatabase.Builder<${model.qualifiedName}>"
            )
            appendLine("        publicBuilder.apply(configure).build()")
            appendLine("    }")
            appendLine("}")
        }

        codeGenerator.createNewFile(
            dependencies = Dependencies(
                aggregating = true,
                sourceFile,
            ),
            packageName = model.packageName,
            fileName = model.factoryFileName,
            extensionName = "kt",
        ).bufferedWriter(Charsets.UTF_8).use { writer ->
            writer.write(content)
        }

        logger.info(
            "RoomKit generated database factory: " +
                    model.factoryFileName,
            database,
        )
    }
}
