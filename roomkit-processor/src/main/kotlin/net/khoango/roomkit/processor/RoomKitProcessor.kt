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
import com.google.devtools.ksp.symbol.KSFunctionDeclaration
import com.google.devtools.ksp.symbol.Modifier
import com.google.devtools.ksp.symbol.KSType
import com.google.devtools.ksp.symbol.KSTypeReference
import java.io.OutputStreamWriter
import com.google.devtools.ksp.symbol.Nullability
import com.google.devtools.ksp.symbol.Variance

private const val DAO_ANNOTATION = "net.khoango.roomkit.RoomKitDao"
private const val SELECT_ALL_ANNOTATION = "net.khoango.roomkit.SelectAll"
private const val ROOM_ENTITY_ANNOTATION = "androidx.room.Entity"

internal class RoomKitProcessor(
    private val codeGenerator: CodeGenerator,
    private val logger: KSPLogger,
) : SymbolProcessor {

    private val processedDaos = mutableSetOf<String>()

    override fun process(resolver: Resolver): List<com.google.devtools.ksp.symbol.KSAnnotated> {
        val deferred = mutableListOf<com.google.devtools.ksp.symbol.KSAnnotated>()
        resolver.getSymbolsWithAnnotation(DAO_ANNOTATION).forEach { symbol ->
            val dao = symbol as? KSClassDeclaration
            if (dao == null) {
                logger.error("@RoomKitDao can only be applied to an interface.", symbol)
                return@forEach
            }
            if (dao.classKind != com.google.devtools.ksp.symbol.ClassKind.INTERFACE) {
                logger.error("@RoomKitDao can only be applied to an interface.", dao)
                return@forEach
            }
            val daoName = dao.qualifiedName?.asString()
            if (daoName != null && daoName in processedDaos) return@forEach
            if (!dao.validate()) {
                deferred += dao
                return@forEach
            }
            if (daoName != null) processedDaos += daoName
            generateDao(dao)
        }
        return deferred
    }

    private fun generateDao(dao: KSClassDeclaration) {
        val sourceFile = dao.containingFile
        if (sourceFile == null) {
            logger.error("Unable to locate the source file for this DAO.", dao)
            return
        }

        val selectMethods = dao.getDeclaredFunctions()
            .filter { it.hasAnnotation(SELECT_ALL_ANNOTATION) }
            .toList()

        if (selectMethods.isEmpty()) {
            logger.error("@RoomKitDao must declare at least one @SelectAll method in this prototype.", dao)
            return
        }

        val methodModels = selectMethods.mapNotNull { method ->
            analyzeSelectAll(method)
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

    private fun analyzeSelectAll(method: KSFunctionDeclaration): SelectAllModel? {
        if (method.parameters.isNotEmpty()) {
            logger.error("@SelectAll methods must not declare parameters in Phase 1.", method)
            return null
        }
        if (method.typeParameters.isNotEmpty()) {
            logger.error("Generic @SelectAll methods are not supported.", method)
            return null
        }
        val returnTypeRef = method.returnType
        if (returnTypeRef == null) {
            logger.error("@SelectAll method must declare a return type.", method)
            return null
        }

        val entityType = extractEntityType(returnTypeRef)
        if (entityType == null) {
            logger.error(
                "Unsupported @SelectAll return type. Use List<Entity> or Flow<List<Entity>>.",
                method,
            )
            return null
        }

        val entityDeclaration = entityType.declaration as? KSClassDeclaration
        if (entityDeclaration == null || !entityDeclaration.hasAnnotation(ROOM_ENTITY_ANNOTATION)) {
            logger.error("The @SelectAll element type must be annotated with androidx.room.Entity.", method)
            return null
        }

        val tableName = entityDeclaration.roomTableName()
            ?: entityDeclaration.simpleName.asString()
        val escapedTableName = tableName.replace("`", "``")
        val returnType = returnTypeRef.resolve().toKotlinTypeName()

        return SelectAllModel(
            name = method.simpleName.asString(),
            returnType = returnType,
            query = "SELECT * FROM `$escapedTableName`",
            isSuspend = Modifier.SUSPEND in method.modifiers,
        )
    }

    /** Supports List<T> and Flow<List<T>> for the initial feasibility prototype. */
    private fun extractEntityType(returnTypeReference: KSTypeReference): KSType? {
        val returnType = returnTypeReference.resolve()
        val returnDeclaration = returnType.declaration
        val returnName = returnDeclaration.qualifiedName?.asString()

        val listType = when (returnName) {
            "kotlin.collections.List", "kotlin.collections.MutableList" -> returnType
            "kotlinx.coroutines.flow.Flow" -> {
                val flowArgument = returnType.arguments.singleOrNull()?.type ?: return null
                val flowValueType = flowArgument.resolve()
                val flowValueName = flowValueType.declaration.qualifiedName?.asString()
                if (flowValueName != "kotlin.collections.List" &&
                    flowValueName != "kotlin.collections.MutableList"
                ) return null
                flowValueType
            }
            else -> return null
        }
        return listType.arguments.singleOrNull()?.type?.resolve()
    }

    private fun String.toKotlinStringLiteral(): String =
        "\"" + replace("\\", "\\\\")
            .replace("\"", "\\\"")
            .replace("\$", "\\\$")
            .replace("\n", "\\n") + "\""

    private fun KSClassDeclaration.roomTableName(): String? {
        val entityAnnotation = annotations.firstOrNull { annotation ->
            annotation.annotationType.resolve().declaration.qualifiedName?.asString() == ROOM_ENTITY_ANNOTATION
        } ?: return null
        val tableName = entityAnnotation.arguments
            .firstOrNull { it.name?.asString() == "tableName" }
            ?.value as? String
        return tableName?.takeIf { it.isNotBlank() }
    }

    private fun KSFunctionDeclaration.hasAnnotation(qualifiedName: String): Boolean =
        annotations.any {
            it.annotationType.resolve().declaration.qualifiedName?.asString() == qualifiedName
        }

    private fun KSClassDeclaration.hasAnnotation(qualifiedName: String): Boolean =
        annotations.any {
            it.annotationType.resolve().declaration.qualifiedName?.asString() == qualifiedName
        }

    private data class SelectAllModel(
        val name: String,
        val returnType: String,
        val query: String,
        val isSuspend: Boolean,
    )
}


private fun KSType.toKotlinTypeName(): String {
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

            if (argument.variance == Variance.STAR ||
                argumentType == null
            ) {
                "*"
            } else {
                val typeName = argumentType.resolve().toKotlinTypeName()

                when (argument.variance) {
                    Variance.COVARIANT -> "out $typeName"
                    Variance.CONTRAVARIANT -> "in $typeName"
                    else -> typeName
                }
            }
        }
    }

    val nullableSuffix = if (nullability == Nullability.NULLABLE) {
        "?"
    } else {
        ""
    }

    return "$qualifiedName$typeArguments$nullableSuffix"
}

