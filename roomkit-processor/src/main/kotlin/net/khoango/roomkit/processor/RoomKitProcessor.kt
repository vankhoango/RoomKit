package net.khoango.roomkit.processor

import com.google.devtools.ksp.containingFile
import com.google.devtools.ksp.getDeclaredFunctions
import com.google.devtools.ksp.validate
import com.google.devtools.ksp.processing.CodeGenerator
import com.google.devtools.ksp.processing.Dependencies
import com.google.devtools.ksp.processing.KSPLogger
import com.google.devtools.ksp.processing.Resolver
import com.google.devtools.ksp.processing.SymbolProcessor
import com.google.devtools.ksp.symbol.KSClassDeclaration
import net.khoango.roomkit.processor.common.AnnotationNames
import net.khoango.roomkit.processor.common.hasAnnotation
import net.khoango.roomkit.processor.common.toKotlinStringLiteral
import net.khoango.roomkit.processor.database.DatabaseProcessor
import net.khoango.roomkit.processor.query.select.SelectAllHandler
import java.io.OutputStreamWriter
import com.google.devtools.ksp.symbol.ClassKind
import com.google.devtools.ksp.symbol.KSAnnotated
import com.google.devtools.ksp.ApiFeatures
import com.google.devtools.ksp.buildApiFeatures

internal class RoomKitProcessor(
    private val codeGenerator: CodeGenerator,
    private val logger: KSPLogger,
) : SymbolProcessor {

    override val apiFeatures: ApiFeatures = buildApiFeatures {}
    private val selectAllHandler = SelectAllHandler(logger)
    private val processedDaos = mutableSetOf<String>()

    private val databaseProcessor = DatabaseProcessor(
        codeGenerator = codeGenerator,
        logger = logger,
        apiFeatures = apiFeatures,
    )

    override fun process(resolver: Resolver): List<KSAnnotated> {
        val deferred = mutableListOf<KSAnnotated>()
        resolver.getSymbolsWithAnnotation(AnnotationNames.ROOMKIT_DAO).forEach { symbol ->
            val dao = symbol as? KSClassDeclaration
            if (dao == null) {
                logger.error("@RoomKitDao can only be applied to an interface.", symbol)
                return@forEach
            }
            if (dao.classKind != ClassKind.INTERFACE) {
                logger.error("@RoomKitDao can only be applied to an interface.", dao)
                return@forEach
            }
            val daoName = dao.qualifiedName?.asString()
            if (daoName != null && daoName in processedDaos) return@forEach
            if (!dao.validate(apiFeatures = apiFeatures)) {
                deferred += dao
                return@forEach
            }
            if (daoName != null) processedDaos += daoName
            generateDao(dao)
        }

        deferred += databaseProcessor.process(resolver)

        return deferred
    }

    private fun generateDao(dao: KSClassDeclaration) {
        val sourceFile = dao.containingFile
        if (sourceFile == null) {
            logger.error("Unable to locate the source file for this DAO.", dao)
            return
        }

        val selectMethods = dao.getDeclaredFunctions()
            .filter { it.hasAnnotation(selectAllHandler.annotationName) }
            .toList()

        if (selectMethods.isEmpty()) {
            logger.error("@RoomKitDao must declare at least one @SelectAll method in this prototype.", dao)
            return
        }

        val methodModels = selectMethods.mapNotNull { method ->
            selectAllHandler.analyze(method)
        }
        if (methodModels.size != selectMethods.size) return

        val packageName = dao.packageName.asString()
        val originalName = dao.simpleName.asString()
        val generatedName = "${originalName}_RoomKit"
        val originalQualifiedName = dao.qualifiedName?.asString()
        if (originalQualifiedName == null) {
            logger.error("Local or anonymous DAO declarations are not supported.", dao)
            return
        }

        val file = codeGenerator.createNewFile(
            Dependencies(false, sourceFile),
            packageName,
            generatedName,
        )
        OutputStreamWriter(file, Charsets.UTF_8).use { writer ->
            writer.appendLine("package $packageName")
            writer.appendLine()
            writer.appendLine("@androidx.room.Dao")
            writer.appendLine("public interface $generatedName : $originalQualifiedName {")
            methodModels.forEach { method ->
                writer.appendLine("    @androidx.room.Query(${method.query.toKotlinStringLiteral()})")
                val suspendKeyword = if (method.isSuspend) "suspend " else ""
                writer.appendLine(
                    "    override ${suspendKeyword}fun ${method.name}(): ${method.returnType}"
                )
            }
            writer.appendLine("}")
        }
        logger.info("RoomKit generated $packageName.$generatedName", dao)
    }
}
