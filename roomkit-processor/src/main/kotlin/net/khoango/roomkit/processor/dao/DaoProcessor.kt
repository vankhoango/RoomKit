package net.khoango.roomkit.processor.dao

import com.google.devtools.ksp.ApiFeatures
import com.google.devtools.ksp.containingFile
import com.google.devtools.ksp.getDeclaredFunctions
import com.google.devtools.ksp.validate
import com.google.devtools.ksp.processing.CodeGenerator
import com.google.devtools.ksp.processing.KSPLogger
import net.khoango.roomkit.processor.common.DiagnosticCode
import net.khoango.roomkit.processor.common.roomKitError
import com.google.devtools.ksp.processing.Resolver
import com.google.devtools.ksp.symbol.ClassKind
import com.google.devtools.ksp.symbol.KSAnnotated
import com.google.devtools.ksp.symbol.KSClassDeclaration
import net.khoango.roomkit.processor.common.AnnotationNames
import net.khoango.roomkit.processor.common.hasAnnotation
import net.khoango.roomkit.processor.query.QueryHandler
import net.khoango.roomkit.processor.query.delete.DeleteAllHandler
import net.khoango.roomkit.processor.query.delete.DeleteWhereHandler
import net.khoango.roomkit.processor.query.delete.DeleteByIdsHandler
import net.khoango.roomkit.processor.query.delete.DeleteByIdHandler
import net.khoango.roomkit.processor.query.select.CountHandler
import net.khoango.roomkit.processor.query.select.ExistsHandler
import net.khoango.roomkit.processor.query.select.SelectOneHandler
import net.khoango.roomkit.processor.query.select.SelectAllHandler
import net.khoango.roomkit.processor.query.select.SelectByIdsHandler
import net.khoango.roomkit.processor.query.select.SelectByIdHandler
import net.khoango.roomkit.processor.query.select.SelectWhereHandler

internal class DaoProcessor(
    codeGenerator: CodeGenerator,
    private val logger: KSPLogger,
    private val apiFeatures: ApiFeatures,
) {
    private val generator = DaoGenerator(codeGenerator, logger)
    private val handlers: List<QueryHandler> = listOf(
        SelectAllHandler(logger),
        SelectOneHandler(logger),
        SelectByIdHandler(logger),
        SelectByIdsHandler(logger),
        SelectWhereHandler(logger),
        CountHandler(logger),
        ExistsHandler(logger),
        DeleteAllHandler(logger),
        DeleteByIdHandler(logger),
        DeleteByIdsHandler(logger),
        DeleteWhereHandler(logger),
    )
    private val processedDaos = mutableSetOf<String>()

    fun process(resolver: Resolver): List<KSAnnotated> {
        val deferred = mutableListOf<KSAnnotated>()
        resolver.getSymbolsWithAnnotation(AnnotationNames.ROOMKIT_DAO).forEach { symbol ->
            val dao = symbol as? KSClassDeclaration
            if (dao == null) {
                logger.roomKitError(DiagnosticCode.DAO_PROCESSOR_01, "@RoomKitDao can only be applied to an interface.", symbol)
                return@forEach
            }
            if (dao.classKind != ClassKind.INTERFACE) {
                logger.roomKitError(DiagnosticCode.DAO_PROCESSOR_02, "@RoomKitDao can only be applied to an interface.", dao)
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

        return deferred
    }

    private fun generateDao(dao: KSClassDeclaration) {
        val sourceFile = dao.containingFile
        if (sourceFile == null) {
            logger.roomKitError(DiagnosticCode.DAO_PROCESSOR_03, "Unable to locate the source file for this DAO.", dao)
            return
        }

        val methodModels = mutableListOf<DaoMethodModel>()
        for (method in dao.getDeclaredFunctions()) {
            val matching = handlers.filter { method.hasAnnotation(it.annotationName) }
            if (matching.isEmpty()) continue
            if (matching.size > 1) {
                logger.roomKitError(DiagnosticCode.DAO_PROCESSOR_04, "A DAO method must not use multiple RoomKit query annotations.", method)
                return
            }
            val model = matching.single().analyze(method) ?: return
            methodModels += model
        }
        if (methodModels.isEmpty()) {
            logger.roomKitError(DiagnosticCode.DAO_PROCESSOR_05, "@RoomKitDao must declare at least one supported RoomKit query method.", dao)
            return
        }
        generator.generate(dao, sourceFile, methodModels)
    }
}
