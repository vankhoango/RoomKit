package net.khoango.roomkit.compiler.query

import com.google.devtools.ksp.symbol.KSFunctionDeclaration
import net.khoango.roomkit.compiler.dao.DaoMethodModel

/** Defines the processing contract for a RoomKit query annotation. */
internal interface QueryHandler {

    /** Fully qualified name of the supported annotation. */
    val annotationName: String

    /**
     * Analyzes an annotated DAO method.
     * Returns null on failure; implementations report validation errors.
     */
    fun analyze(method: KSFunctionDeclaration): DaoMethodModel?
}
