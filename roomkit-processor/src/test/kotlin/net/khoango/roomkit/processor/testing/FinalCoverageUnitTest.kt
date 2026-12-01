package net.khoango.roomkit.processor.testing

import com.google.devtools.ksp.processing.KSPLogger
import com.google.devtools.ksp.symbol.*
import java.lang.reflect.Proxy
import org.junit.Assert.*
import org.junit.Test
import net.khoango.roomkit.processor.query.select.*
import net.khoango.roomkit.processor.query.delete.*
import net.khoango.roomkit.processor.database.DatabaseAnalyzer
import net.khoango.roomkit.processor.entity.CollectionParameterValidator
import net.khoango.roomkit.processor.entity.PrimaryKeyValidator
import net.khoango.roomkit.processor.common.MethodValidator

class FinalCoverageUnitTest {
    private inline fun <reified T> symbol(vararg values: Pair<String, Any?>): T {
        val members = values.toMap()
        val klass = T::class.java
        return klass.cast(Proxy.newProxyInstance(klass.classLoader, arrayOf(klass)) { proxy, method, args ->
            when (method.name) {
                "equals" -> proxy === args?.get(0)
                "hashCode" -> System.identityHashCode(proxy)
                "toString" -> klass.simpleName
                else -> if (members.containsKey(method.name)) members[method.name]
                    else error("Unexpected symbol call: ${method.name}")
            }
        })
    }
    private val errors = mutableListOf<String>()
    private val logger = Proxy.newProxyInstance(KSPLogger::class.java.classLoader,
        arrayOf(KSPLogger::class.java)) { _, method, args ->
        if (method.name == "error") errors.add(args!![0] as String)
        null
    } as KSPLogger
    private fun name(value: String): KSName = symbol("asString" to value)
    private fun method(suspend: Boolean = true, count: Int = 0): KSFunctionDeclaration = symbol(
        "isAbstract" to true, "getTypeParameters" to emptyList<KSTypeParameter>(),
        "getExtensionReceiver" to null, "getModifiers" to if (suspend) setOf(Modifier.SUSPEND) else emptySet<Modifier>(),
        "getParameters" to List(count) { symbol<KSValueParameter>() },
        "getReturnType" to null, "getAnnotations" to emptySequence<KSAnnotation>())
    private fun diagnostic(code: String) {
        assertEquals(1, errors.size)
        assertTrue(errors.single(), errors.single().contains("[RoomKit $code]"))
    }
    private fun type(qualified: String?, nullable: Nullability = Nullability.NOT_NULL,
                     arguments: List<KSTypeArgument> = emptyList()): KSType = symbol(
        "getDeclaration" to symbol<KSClassDeclaration>("getQualifiedName" to qualified?.let(::name)),
        "getNullability" to nullable, "getArguments" to arguments)
    private fun argument(variance: Variance, type: KSType?): KSTypeArgument = symbol(
        "getVariance" to variance, "getType" to type?.let { symbol<KSTypeReference>("resolve" to it) })

    // Batch 10: defensive declaration paths not expressible in valid Kotlin source.
    @Test fun databaseWithoutQualifiedName() {
        val db = symbol<KSClassDeclaration>("getClassKind" to ClassKind.CLASS,
            "getModifiers" to setOf(Modifier.ABSTRACT), "getQualifiedName" to null)
        assertNull(DatabaseAnalyzer(logger).analyze(db))
        assertTrue(errors.isEmpty())
    }
    @Test fun databaseWithoutAnnotation() {
        val db = symbol<KSClassDeclaration>("getClassKind" to ClassKind.CLASS,
            "getModifiers" to setOf(Modifier.ABSTRACT), "getQualifiedName" to name("fixture.Db"),
            "getAnnotations" to emptySequence<KSAnnotation>())
        assertNull(DatabaseAnalyzer(logger).analyze(db))
        assertTrue(errors.isEmpty())
    }
    @Test fun selectAllMissingReturnType() {
        assertNull(SelectAllHandler(logger).analyze(method(count = 0)))
        diagnostic("RK1103")
    }
    @Test fun deleteAllMissingReturnType() {
        assertNull(DeleteAllHandler(logger).analyze(method(count = 0)))
        diagnostic("RK1703")
    }
    @Test fun deleteByIdMissingReturnType() {
        assertNull(DeleteByIdHandler(logger).analyze(method(count = 1)))
        diagnostic("RK1803")
    }
    @Test fun deleteByIdsMissingReturnType() {
        assertNull(DeleteByIdsHandler(logger).analyze(method(count = 1)))
        diagnostic("RK2603")
    }
    @Test fun deleteWhereMissingReturnType() {
        assertNull(DeleteWhereHandler(logger).analyze(method(count = 0)))
        diagnostic("RK2303")
    }
    @Test fun countMissingReturnType() {
        assertNull(CountHandler(logger).analyze(method(count = 0)))
        diagnostic("RK1502")
    }
    @Test fun existsMissingReturnType() {
        assertNull(ExistsHandler(logger).analyze(method(count = 0)))
        diagnostic("RK1602")
    }
    @Test fun selectOneMissingReturnType() {
        assertNull(SelectOneHandler(logger).analyze(method(count = 0)))
        diagnostic("RK2402")
    }
    @Test fun selectByIdMissingReturnType() {
        assertNull(SelectByIdHandler(logger).analyze(method(count = 1)))
        diagnostic("RK1202")
    }
    @Test fun selectByIdsMissingReturnType() {
        assertNull(SelectByIdsHandler(logger).analyze(method(count = 1)))
        diagnostic("RK2502")
    }
    @Test fun selectWhereMissingReturnType() {
        assertNull(SelectWhereHandler(logger).analyze(method(count = 1)))
        diagnostic("RK1302")
    }
    // Batch 13: collection and parameter contracts.
    @Test fun collectionMissingArguments() = assertNull(CollectionParameterValidator.elementType(type("kotlin.collections.List")))
    @Test fun collectionUnknownDeclaration() = assertNull(CollectionParameterValidator.elementType(type(null)))
    @Test fun collectionPlatformType() = assertNull(CollectionParameterValidator.elementType(type("kotlin.collections.List", Nullability.PLATFORM)))
    @Test fun collectionContravariant() = assertNull(CollectionParameterValidator.elementType(type("kotlin.collections.List", arguments = listOf(argument(Variance.CONTRAVARIANT, type("kotlin.Long"))))))
    @Test fun collectionMissingReference() = assertNull(CollectionParameterValidator.elementType(type("kotlin.collections.List", arguments = listOf(argument(Variance.INVARIANT, null)))))
    @Test fun collectionCovariant() {
        val element = type("kotlin.Long")
        assertSame(element, CollectionParameterValidator.elementType(type("kotlin.collections.Set", arguments = listOf(argument(Variance.COVARIANT, element)))))
    }
    @Test fun underscoreOnlyParameter() = assertFalse(MethodValidator.isOrdinaryParameter(symbol<KSValueParameter>(), "___"))
    @Test fun ordinaryUnderscoreParameter() = assertTrue(MethodValidator.isOrdinaryParameter(symbol<KSValueParameter>("isVararg" to false), "_id"))
    @Test fun platformKeyParameter() = assertFalse(PrimaryKeyValidator.matchesParameterType(type("kotlin.Long", Nullability.PLATFORM), type("kotlin.Long")))
}
