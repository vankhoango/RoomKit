package net.khoango.roomkit.compiler.query

import org.junit.Assert.*
import org.junit.Test

class ConstantPredicateTest {
    private fun literal(value: String, type: String, op: String = "=") = ConstantPredicate.literal(value, "kotlin.$type", op)

    @Test fun validConstants() {
        assertEquals("1", literal("true", "Boolean"))
        assertEquals("0", literal("false", "Boolean", "!="))
        assertEquals("'O''Reilly'", literal("O'Reilly", "String"))
        assertEquals("''", literal("", "String"))
        assertEquals("'a%'", literal("a%", "String", "LIKE"))
        for (type in listOf("Byte", "Short", "Int", "Long")) assertEquals("12", literal("+12", type))
        for (type in listOf("Float", "Double")) assertEquals("1.5", literal("1.5", type))
    }

    @Test fun invalidConstants() {
        assertNull(literal("TRUE", "Boolean"))
        assertNull(literal("true", "Boolean", ">"))
        assertNull(literal("128", "Byte"))
        assertNull(literal("32768", "Short"))
        assertNull(literal("2147483648", "Int"))
        assertNull(literal("9223372036854775808", "Long"))
        assertNull(literal("NaN", "Float"))
        assertNull(literal("1e999", "Double"))
        assertNull(literal("1", "Int", "LIKE"))
        assertNull(literal("a", "String", "IN"))
        assertNull(literal("a", "String", "IS NULL"))
        assertNull(literal("a\n", "String"))
        assertNull(literal("a", "Char"))
        assertNull(literal("1", "Float", "NOT IN"))
        assertNull(literal("1 OR 1=1", "Long"))
    }
}
