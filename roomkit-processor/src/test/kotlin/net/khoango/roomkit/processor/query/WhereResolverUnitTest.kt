package net.khoango.roomkit.processor.query

import com.google.devtools.ksp.processing.KSPLogger
import com.google.devtools.ksp.symbol.*
import java.lang.reflect.Proxy
import org.junit.Assert.*
import org.junit.Test

class WhereResolverUnitTest {
    private val errors = mutableListOf<String>()
    private val logger = Proxy.newProxyInstance(KSPLogger::class.java.classLoader,
        arrayOf(KSPLogger::class.java)) { _, method, args ->
        if (method.name == "error") errors.add(args!![0] as String)
        null
    } as KSPLogger
    private val resolver = WhereResolver(logger)

    private inline fun <reified T> symbol(vararg values: Pair<String, Any?>): T {
        val members = values.toMap()
        val klass = T::class.java
        return klass.cast(Proxy.newProxyInstance(
            klass.classLoader, arrayOf(klass),
        ) { proxy, method, args ->
            when (method.name) {
                "equals" -> proxy === args?.get(0)
                "hashCode" -> System.identityHashCode(proxy)
                "toString" -> klass.simpleName
                else -> if (members.containsKey(method.name)) members[method.name]
                    else error("Unexpected symbol call: ${method.name}")
            }
        })
    }

    private fun name(value: String): KSName = symbol("asString" to value)

    private fun resolve(args: Map<String, Any?>, allowEmpty: Boolean = false,
                        parameters: List<KSValueParameter> = emptyList(), trailing: Int = 0): WhereModel? {
        val method = symbol<KSFunctionDeclaration>("getParameters" to parameters)
        val entity = symbol<KSClassDeclaration>("getAnnotations" to emptySequence<KSAnnotation>(),
            "getAllProperties" to emptySequence<KSPropertyDeclaration>())
        return resolver.resolve(method, entity, args, "test", allowEmpty, trailing)
    }

    private fun rejects(code: String, args: Map<String, Any?>, allowEmpty: Boolean = false,
                        parameters: List<KSValueParameter> = emptyList(), trailing: Int = 0) {
        errors.clear()
        assertNull(resolve(args, allowEmpty, parameters, trailing))
        assertEquals(1, errors.size)
        assertTrue(errors.single(), errors.single().contains("[RoomKit $code]"))
    }

    private enum class Operator { EQUAL, UNKNOWN }

    @Test fun missingProperty() = rejects("RK1401", emptyMap())
    @Test fun nonStringProperty() = rejects("RK1401", mapOf("property" to 42))
    @Test fun malformedAnd() = rejects("RK1403", mapOf("property" to "id", "and" to listOf(42)))
    @Test fun malformedOr() = rejects("RK1403", mapOf("property" to "id", "or" to listOf(null)))
    @Test fun unsupportedOperatorObject() = rejects("RK1407", mapOf("property" to "id", "operator" to 42))
    @Test fun unsupportedOperatorName() = rejects("RK1407", mapOf("property" to "id", "operator" to "UNKNOWN"))
    @Test fun unsupportedEnum() = rejects("RK1407", mapOf("property" to "id", "operator" to Operator.UNKNOWN))
    @Test fun unfilteredNonDefaultOperator() = rejects("RK1402", mapOf("property" to "", "operator" to "LIKE"), true)
    @Test fun unfilteredOr() = rejects("RK1402", mapOf("property" to "", "or" to listOf(42)), true)
    @Test fun unfilteredDefaultOperatorRepresentations() {
        val declaration = symbol<KSDeclaration>("getSimpleName" to name("EQUAL"))
        val type = symbol<KSType>("getDeclaration" to declaration)
        for (operator in listOf(null, "EQUAL", "fixture.Operator.EQUAL", Operator.EQUAL, name("EQUAL"), declaration, type)) {
            val model = resolve(mapOf("property" to "", "operator" to operator), true)
            assertNotNull(model)
            assertEquals("", model!!.sql)
            assertTrue(model.parameters.isEmpty())
        }
        assertTrue(errors.isEmpty())
    }
    @Test fun malformedConditionContainersAreIgnored() {
        val model = resolve(mapOf("property" to "", "and" to 42, "or" to "invalid"), true)
        assertEquals("", model?.sql)
        assertTrue(errors.isEmpty())
    }
    @Test fun missingParameter() = rejects("RK1404", mapOf("property" to "id"))
    @Test fun trailingParameterCountMismatch() = rejects("RK1404", mapOf("property" to "id", "operator" to "IS_NULL"), trailing = 2)
    @Test fun unknownParameterlessProperty() = rejects("RK1406", mapOf("property" to "id", "operator" to "IS_NOT_NULL"))
    @Test fun emptyPropertyNotAllowed() = rejects("RK1406", mapOf("property" to "", "operator" to "IS_NULL"))
}
