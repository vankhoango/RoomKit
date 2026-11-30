package net.khoango.roomkit.processor

import com.google.devtools.ksp.ApiFeatures
import com.google.devtools.ksp.buildApiFeatures
import com.google.devtools.ksp.processing.CodeGenerator
import com.google.devtools.ksp.processing.KSPLogger
import com.google.devtools.ksp.processing.Resolver
import com.google.devtools.ksp.processing.SymbolProcessor
import com.google.devtools.ksp.symbol.KSAnnotated
import net.khoango.roomkit.processor.dao.DaoProcessor
import net.khoango.roomkit.processor.database.DatabaseProcessor

internal class RoomKitProcessor(
    codeGenerator: CodeGenerator,
    logger: KSPLogger,
) : SymbolProcessor {
    override val apiFeatures: ApiFeatures = buildApiFeatures {}

    private val daoProcessor = DaoProcessor(codeGenerator, logger, apiFeatures)
    private val databaseProcessor = DatabaseProcessor(codeGenerator, logger, apiFeatures)

    override fun process(resolver: Resolver): List<KSAnnotated> =
        daoProcessor.process(resolver) + databaseProcessor.process(resolver)
}
