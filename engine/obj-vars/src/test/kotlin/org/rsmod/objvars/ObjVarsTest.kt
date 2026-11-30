package org.rsmod.objvars

import kotlin.random.Random
import org.junit.jupiter.api.Assertions.assertEquals
import org.junit.jupiter.api.Assertions.assertNotEquals
import org.junit.jupiter.api.Assertions.assertSame
import org.junit.jupiter.api.Assertions.assertThrows
import org.junit.jupiter.api.Assertions.assertTrue
import org.junit.jupiter.api.Test

@OptIn(UncheckedVarObj::class)
class ObjVarsTest {
    @Test
    fun `unset vars read as zero`() {
        assertEquals(0, ObjVars.EMPTY[5])
        assertEquals(0, ObjVars.EMPTY.with(4, 1).with(6, 1)[5])
    }

    @Test
    fun `values survive inserts at the front, middle and back`() {
        val vars = ObjVars.EMPTY.with(5, 50).with(9, 90).with(1, 10).with(7, 70)
        assertEquals(listOf(1 to 10, 5 to 50, 7 to 70, 9 to 90), vars.toPairs())
    }

    @Test
    fun `removing any entry keeps the others`() {
        val vars = ObjVars.EMPTY.with(1, 10).with(5, 50).with(9, 90)
        assertEquals(listOf(5 to 50, 9 to 90), vars.without(1).toPairs())
        assertEquals(listOf(1 to 10, 9 to 90), vars.without(5).toPairs())
        assertEquals(listOf(1 to 10, 5 to 50), vars.without(9).toPairs())
    }

    @Test
    fun `writing zero removes the entry`() {
        val vars = ObjVars.EMPTY.with(1, 10).with(5, 50)
        assertEquals(ObjVars.EMPTY.with(5, 50), vars.with(1, 0))
        assertSame(ObjVars.EMPTY, vars.with(1, 0).with(5, 0))
        assertSame(ObjVars.EMPTY, ObjVars.EMPTY.with(1, 0))
    }

    @Test
    fun `unchanged writes return the same instance`() {
        val vars = ObjVars.EMPTY.with(1, 10)
        assertSame(vars, vars.with(1, 10))
        assertSame(vars, vars.with(2, 0))
        assertSame(vars, vars.without(2))
    }

    @Test
    fun `writes never change the original`() {
        val vars = ObjVars.EMPTY.with(1, 10).with(5, 50)
        vars.with(1, 11)
        vars.with(3, 30)
        vars.without(5)
        assertEquals(listOf(1 to 10, 5 to 50), vars.toPairs())
        assertTrue(ObjVars.EMPTY.isEmpty())
    }

    @Test
    fun `equality ignores write order and compares every id and value`() {
        val vars = ObjVars.EMPTY.with(1, 10).with(5, 50)
        val reordered = ObjVars.EMPTY.with(5, 1).with(1, 10).with(5, 50)
        assertEquals(vars, reordered)
        assertEquals(vars.hashCode(), reordered.hashCode())
        assertNotEquals(vars, vars.with(5, 51))
        assertNotEquals(vars, vars.without(5))
        assertNotEquals(vars, ObjVars.EMPTY.with(1, 10).with(6, 50))
    }

    @Test
    fun `sign bit is preserved and is not empty`() {
        val vars = ObjVars.EMPTY.with(1, Int.MIN_VALUE).with(2, -1)
        assertEquals(Int.MIN_VALUE, vars[1])
        assertEquals(-1, vars[2])
        assertTrue(vars.isNotEmpty())
    }

    @Test
    fun `negative ids are rejected`() {
        assertThrows(IllegalArgumentException::class.java) { ObjVars.EMPTY.with(-1, 1) }
    }

    @Test
    fun `random writes match a sorted map`() {
        val random = Random(1)
        val expected = sortedMapOf<Int, Int>()
        var vars = ObjVars.EMPTY
        repeat(5_000) {
            val id = random.nextInt(0, 24)
            val value = if (random.nextInt(3) == 0) 0 else random.nextInt()
            vars = vars.with(id, value)
            if (value == 0) expected.remove(id) else expected[id] = value
            assertEquals(expected.toList(), vars.toPairs())
            assertEquals(expected.size, vars.size)
        }
    }

    private fun ObjVars.toPairs(): List<Pair<Int, Int>> = buildList {
        forEach { id, value -> add(id to value) }
    }
}
