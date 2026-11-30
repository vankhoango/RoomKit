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
import com.google.devtools.ksp.symbol.ClassKind
import com.google.devtools.ksp.symbol.KSAnnotated
import com.google.devtools.ksp.ApiFeatures
import com.google.devtools.ksp.buildApiFeatures

private const val DAO_ANNOTATION = "net.khoango.roomkit.RoomKitDao"
private const val SELECT_ALL_ANNOTATION = "net.khoango.roomkit.SelectAll"
private const val ROOM_ENTITY_ANNOTATION = "androidx.room.Entity"
private const val DATABASE_ANNOTATION = "net.khoango.roomkit.RoomKitDatabase"



private data class DatabaseModel(
    val packageName: String,
    val simpleName: String,
    val qualifiedName: String,
    val entities: List<String>,
    val version: Int,
    val exportSchema: Boolean,
    val daoAccessors: List<DaoAccessorModel>,
) {
    val generatedName: String
        get() = "${simpleName}_RoomKit"

    val factoryFileName: String
        get() = "${simpleName}_RoomKitFactory"

    val factoryFunctionName: String
        get() = "build${simpleName}"

    val inMemoryFactoryFunctionName: String
        get() = "buildInMemory${simpleName}"
}


private data class DaoAccessorModel(
    val name: String,
    val returnType: String,
    val generatedReturnType: String,
)

internal class RoomKitProcessor(
    private val codeGenerator: CodeGenerator,
    private val logger: KSPLogger,
) : SymbolProcessor {

    override val apiFeatures: ApiFeatures = buildApiFeatures {}
    private val processedDaos = mutableSetOf<String>()

    private val processedDatabases = mutableSetOf<String>()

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
            if (!dao.validate(apiFeatures = apiFeatures)) {
                deferred += dao
                return@forEach
            }
            if (daoName != null) processedDaos += daoName
            generateDao(dao)
        }

        resolver.getSymbolsWithAnnotation(DATABASE_ANNOTATION)
            .forEach { symbol ->
                val database = symbol as? KSClassDeclaration

                if (database == null) {
                    logger.error(
                        "@RoomKitDatabase requires a class.",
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

                val model = analyzeDatabase(database)
                    ?: return@forEach

                generateDatabase(database, model)
                generateDatabaseFactory(database, model)

                processedDatabases += name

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


    private fun generateDatabase(
        database: KSClassDeclaration,
        model: DatabaseModel,
    ) {
        val sourceFile = requireNotNull(database.containingFile)

        val content = buildString {
            if (model.packageName.isNotEmpty()) {
                appendLine("package ${model.packageName}")
                appendLine()
            }

            appendLine("@androidx.room.Database(")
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


    private fun generateDatabaseFactory(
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

    private fun analyzeDatabase(
        database: KSClassDeclaration,
    ): DatabaseModel? {
        if (
            database.classKind != ClassKind.CLASS ||
            Modifier.ABSTRACT !in database.modifiers
        ) {
            logger.error(
                "@RoomKitDatabase requires an abstract class.",
                database,
            )
            return null
        }

        val qualifiedName = database.qualifiedName?.asString()
            ?: return null

        val annotation = database.annotations.firstOrNull {
            it.annotationType.resolve()
                .declaration.qualifiedName?.asString() ==
                    DATABASE_ANNOTATION
        } ?: return null

        val arguments = annotation.arguments.associate {
            it.name?.asString() to it.value
        }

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
            logger.error(
                "@RoomKitDatabase requires at least one entity.",
                database,
            )
            return null
        }

        if (version < 1) {
            logger.error(
                "Database version must be greater than zero.",
                database,
            )
            return null
        }

        val daoAccessors = mutableListOf<DaoAccessorModel>()

        for (function in database.getDeclaredFunctions()) {
            if (Modifier.ABSTRACT !in function.modifiers) {
                continue
            }

            val returnType = function.returnType?.resolve()
                ?: continue

            val dao = returnType.declaration
                    as? KSClassDeclaration ?: continue

            val isRoomKitDao = dao.annotations.any {
                it.annotationType.resolve()
                    .declaration.qualifiedName?.asString() ==
                        DAO_ANNOTATION
            }

            if (!isRoomKitDao) continue

            if (
                function.parameters.isNotEmpty() ||
                function.typeParameters.isNotEmpty() ||
                Modifier.SUSPEND in function.modifiers ||
                returnType.nullability ==
                com.google.devtools.ksp.symbol.Nullability.NULLABLE
            ) {
                logger.error(
                    "RoomKit DAO accessors must be non-suspend, " +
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
            logger.error(
                "No RoomKit DAO accessors found.",
                database,
            )
            return null
        }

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

    private data class SelectAllModel(
        val name: String,
        val returnType: String,
        val query: String,
        val isSuspend: Boolean,
    )

    private data class SelectAllOptions(
        val orderBy: String,
        val descending: Boolean,
        val limit: Int,
    )

    private fun extractSelectAllOptions(
        function: KSFunctionDeclaration,
    ): SelectAllOptions? {
        val annotation = function.annotations.firstOrNull {
            it.annotationType.resolve()
                .declaration.qualifiedName?.asString() ==
                    SELECT_ALL_ANNOTATION
        } ?: return null

        val arguments = annotation.arguments.associate {
            it.name?.asString() to it.value
        }

        val orderBy = arguments["orderBy"] as? String ?: ""
        val descending = arguments["descending"] as? Boolean ?: false
        val limit = arguments["limit"] as? Int ?: -1

        if (limit < -1) {
            logger.error(
                "@SelectAll limit must be -1 or a non-negative integer.",
                function,
            )
            return null
        }

        if (orderBy.isNotEmpty() && orderBy.isBlank()) {
            logger.error(
                "@SelectAll orderBy must not contain only whitespace.",
                function,
            )
            return null
        }

        if (descending && orderBy.isEmpty()) {
            logger.error(
                "@SelectAll descending requires an orderBy column.",
                function,
            )
            return null
        }

        return SelectAllOptions(
            orderBy = orderBy,
            descending = descending,
            limit = limit,
        )
    }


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

