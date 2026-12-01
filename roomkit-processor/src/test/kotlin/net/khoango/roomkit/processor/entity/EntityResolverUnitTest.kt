package net.khoango.roomkit.processor.entity

import com.google.devtools.ksp.symbol.*
import java.lang.reflect.Proxy
import org.junit.Assert.*
import org.junit.Test

class EntityResolverUnitTest {
    private val resolver = EntityResolver()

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

    private fun declaration(qualified: String?, simple: String = "Entry"): KSClassDeclaration =
        symbol("getQualifiedName" to qualified?.let(::name), "getSimpleName" to name(simple),
            "getAnnotations" to emptySequence<KSAnnotation>())

    private fun type(qualified: String?, nullability: Nullability = Nullability.NOT_NULL,
                     arguments: List<KSTypeArgument> = emptyList()): KSType =
        symbol("getDeclaration" to declaration(qualified), "getNullability" to nullability,
            "getArguments" to arguments)

    private fun reference(type: KSType): KSTypeReference = symbol("resolve" to type)
    private fun argument(type: KSType?): KSTypeArgument = symbol("getType" to type?.let(::reference))
    private fun list(vararg args: KSTypeArgument): KSType =
        type("kotlin.collections.List", arguments = args.toList())
    private fun flow(vararg args: KSTypeArgument): KSType =
        type("kotlinx.coroutines.flow.Flow", arguments = args.toList())

    @Test fun missingListArgument() = assertNull(resolver.extractEntityType(reference(list())))
    @Test fun multipleListArguments() = assertNull(resolver.extractEntityType(reference(list(argument(type("A")), argument(type("B"))))))
    @Test fun starListArgument() = assertNull(resolver.extractEntityType(reference(list(argument(null)))))
    @Test fun missingFlowArgument() = assertNull(resolver.extractEntityType(reference(flow())))
    @Test fun starFlowArgument() = assertNull(resolver.extractEntityType(reference(flow(argument(null)))))
    @Test fun flowOfScalar() = assertNull(resolver.extractEntityType(reference(flow(argument(type("kotlin.Long"))))))
    @Test fun flowOfUnnamedType() = assertNull(resolver.extractEntityType(reference(flow(argument(type(null))))))
    @Test fun unnamedReturnType() = assertNull(resolver.extractEntityType(reference(type(null))))
    @Test fun listElementIdentity() {
        val element = type("fixture.Entry")
        assertSame(element, resolver.extractEntityType(reference(list(argument(element)))))
    }
    @Test fun flowMutableListElementIdentity() {
        val element = type("fixture.Entry")
        val collection = type("kotlin.collections.MutableList", arguments = listOf(argument(element)))
        assertSame(element, resolver.extractEntityType(reference(flow(argument(collection)))))
    }
    @Test fun nullableFlowRejected() = assertNull(resolver.extractSingleEntityType(type("kotlinx.coroutines.flow.Flow", Nullability.NULLABLE)))
    @Test fun missingSingleFlowArgument() = assertNull(resolver.extractSingleEntityType(flow()))
    @Test fun starSingleFlowArgument() = assertNull(resolver.extractSingleEntityType(flow(argument(null))))
    @Test fun nonNullableSingleRejected() = assertNull(resolver.extractSingleEntityType(type("fixture.Entry")))
    @Test fun platformSingleRejected() = assertNull(resolver.extractSingleEntityType(type("fixture.Entry", Nullability.PLATFORM)))
    @Test fun nullableTypeParameterRejected() {
        val parameter = symbol<KSTypeParameter>("getQualifiedName" to null)
        val value = symbol<KSType>("getDeclaration" to parameter, "getNullability" to Nullability.NULLABLE)
        assertNull(resolver.extractSingleEntityType(value))
    }
    @Test fun nonEntityRejected() = assertFalse(resolver.isEntity(declaration("fixture.Entry")))
    @Test fun unannotatedTableFallsBackToSimpleName() = assertEquals("Entry", resolver.resolveTableName(declaration("fixture.Entry")))
}
