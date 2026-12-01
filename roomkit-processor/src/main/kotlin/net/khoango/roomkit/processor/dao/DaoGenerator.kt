package net.khoango.roomkit.processor.dao

import com.google.devtools.ksp.processing.CodeGenerator
import com.google.devtools.ksp.processing.Dependencies
import com.google.devtools.ksp.processing.KSPLogger
import net.khoango.roomkit.processor.common.DiagnosticCode
import net.khoango.roomkit.processor.common.roomKitError
import com.google.devtools.ksp.symbol.KSClassDeclaration
import com.google.devtools.ksp.symbol.KSFile
import net.khoango.roomkit.processor.common.toKotlinStringLiteral
import java.io.OutputStreamWriter

internal class DaoGenerator(
    private val codeGenerator: CodeGenerator,
    private val logger: KSPLogger,
) {
    fun generate(
        dao: KSClassDeclaration,
        sourceFile: KSFile,
        methodModels: List<DaoMethodModel>,
    ) {
        val packageName = dao.packageName.asString()
        val originalName = dao.simpleName.asString()
        val generatedName = "${originalName}_RoomKit"
        val originalQualifiedName = dao.qualifiedName?.asString()
        if (originalQualifiedName == null) {
            logger.roomKitError(DiagnosticCode.DAO_GENERATOR_01, "Local or anonymous DAO declarations are not supported.", dao)
            return
        }

        val file = codeGenerator.createNewFile(
            // DAO SQL depends on entity metadata, not just the DAO declaration.
            Dependencies(aggregating = true, sourceFile),
            packageName,
            generatedName,
        )
        OutputStreamWriter(file, Charsets.UTF_8).use { writer ->
            writer.appendLine("package $packageName")
            writer.appendLine()
            writer.appendLine("@androidx.room3.Dao")
            writer.appendLine("public interface $generatedName : $originalQualifiedName {")
            methodModels.forEach { method ->
                writer.appendLine("    @androidx.room3.Query(${method.query.toKotlinStringLiteral()})")
                val suspendKeyword = if (method.isSuspend) "suspend " else ""
                val parameters = method.parameters.joinToString(", ") { "${it.name}: ${it.type}" }
                writer.appendLine(
                    "    override ${suspendKeyword}fun ${method.name}($parameters): ${method.returnType}"
                )
            }
            writer.appendLine("}")
        }
        logger.info("RoomKit generated $packageName.$generatedName", dao)
    }
}
