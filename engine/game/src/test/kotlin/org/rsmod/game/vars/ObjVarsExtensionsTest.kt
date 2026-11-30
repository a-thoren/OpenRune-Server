package org.rsmod.game.vars

import dev.openrune.types.VarObjBitType
import dev.openrune.types.VarObjType
import org.junit.jupiter.api.Assertions.assertEquals
import org.junit.jupiter.api.Assertions.assertSame
import org.junit.jupiter.api.Assertions.assertThrows
import org.junit.jupiter.api.Test
import org.rsmod.objvars.ObjVars

class ObjVarsExtensionsTest {
    @Test
    fun `bit ranges on one varobj do not disturb each other`() {
        val vars = ObjVars.EMPTY.with(LOW, 9).with(MIDDLE, 1000).with(HIGH, 12)
        assertEquals(9, vars[LOW])
        assertEquals(1000, vars[MIDDLE])
        assertEquals(12, vars[HIGH])
        val cleared = vars.without(MIDDLE)
        assertEquals(9, cleared[LOW])
        assertEquals(0, cleared[MIDDLE])
        assertEquals(12, cleared[HIGH])
    }

    @Test
    fun `bit ranges on different varobjs are independent`() {
        val vars = ObjVars.EMPTY.with(LOW, 9).with(OTHER, 3)
        assertEquals(9, vars[LOW])
        assertEquals(3, vars[OTHER])
        assertEquals(ObjVars.EMPTY.with(OTHER, 3), vars.without(BASE))
    }

    @Test
    fun `range ending at bit 31 holds its maximum value`() {
        val vars = ObjVars.EMPTY.with(LOW, 5).with(TOP, 16383)
        assertEquals(16383, vars[TOP])
        assertEquals(5, vars[LOW])
    }

    @Test
    fun `clearing the last bit range empties the vars`() {
        assertSame(ObjVars.EMPTY, ObjVars.EMPTY.with(HIGH, 12).without(HIGH))
    }

    @Test
    fun `values outside the bit range are rejected`() {
        assertEquals(15, ObjVars.EMPTY.with(LOW, 15)[LOW])
        assertThrows(IllegalArgumentException::class.java) { ObjVars.EMPTY.with(LOW, 16) }
        assertThrows(IllegalArgumentException::class.java) { ObjVars.EMPTY.with(LOW, -1) }
    }

    @Test
    fun `whole varobj and its bit ranges share one value`() {
        val vars = ObjVars.EMPTY.with(BASE, 0x1F)
        assertEquals(15, vars[LOW])
        assertEquals(1, vars[MIDDLE])
        assertEquals(0x1F, vars[BASE])
    }

    private companion object {
        private val BASE = VarObjType(id = 3)
        private val LOW = VarObjBitType(id = 1, varobj = 3, startBit = 0, endBit = 3)
        private val MIDDLE = VarObjBitType(id = 2, varobj = 3, startBit = 4, endBit = 15)
        private val HIGH = VarObjBitType(id = 3, varobj = 3, startBit = 16, endBit = 19)
        private val TOP = VarObjBitType(id = 4, varobj = 3, startBit = 18, endBit = 31)
        private val OTHER = VarObjBitType(id = 5, varobj = 8, startBit = 0, endBit = 3)
    }
}
