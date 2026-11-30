package org.rsmod.objtx

import org.junit.jupiter.api.Assertions.assertEquals
import org.junit.jupiter.api.Assertions.assertNull
import org.junit.jupiter.api.Assertions.assertTrue
import org.junit.jupiter.api.Test
import org.rsmod.objtx.TransactionInventory.AlwaysStack
import org.rsmod.objtx.TransactionInventory.NormalStack
import org.rsmod.objtx.TransactionInventory.StackType
import org.rsmod.objvars.ObjVars
import org.rsmod.objvars.UncheckedVarObj

/**
 * Items with vars (charges, rolls) are unique. Stacking, deleting by id and multi-item moves must
 * keep them apart from plain copies of the same id.
 */
class VarAwareStackingTest {
    @Test
    fun `plain deposit into a bank does not merge into a copy with vars`() {
        val bank = inv(AlwaysStack, 8, TransactionObj(WHIP, 1, VARS))
        val results = transaction {
            val bankTx = select(bank)
            insert {
                into = bankTx
                obj = WHIP
                strictCount = 1
            }
        }
        assertTrue(results.success, results.toString())
        assertEquals(TransactionObj(WHIP, 1, VARS), bank[0])
        assertEquals(TransactionObj(WHIP, 1), bank[1])
    }

    @Test
    fun `plain deposit stacks onto the plain copy, not the earlier copy with vars`() {
        val bank = inv(AlwaysStack, 8, TransactionObj(WHIP, 1, VARS), TransactionObj(WHIP, 3))
        val results = transaction {
            val bankTx = select(bank)
            insert {
                into = bankTx
                obj = WHIP
                strictCount = 2
            }
        }
        assertTrue(results.success, results.toString())
        assertEquals(TransactionObj(WHIP, 1, VARS), bank[0])
        assertEquals(TransactionObj(WHIP, 5), bank[1])
        assertNull(bank[2])
    }

    @Test
    fun `deposit with vars into a bank takes its own slot`() {
        val bank = inv(AlwaysStack, 8, TransactionObj(WHIP, 4))
        val results = transaction {
            val bankTx = select(bank)
            insert {
                into = bankTx
                obj = WHIP
                vars = VARS
            }
        }
        assertTrue(results.success, results.toString())
        assertEquals(TransactionObj(WHIP, 4), bank[0])
        assertEquals(TransactionObj(WHIP, 1, VARS), bank[1])
    }

    @Test
    fun `delete by id from a bank removes from the plain stack first`() {
        val bank = inv(AlwaysStack, 8, TransactionObj(WHIP, 1, VARS), TransactionObj(WHIP, 5))
        val results = transaction {
            val bankTx = select(bank)
            delete {
                from = bankTx
                obj = WHIP
                strictCount = 2
            }
        }
        assertTrue(results.success, results.toString())
        assertEquals(TransactionObj(WHIP, 1, VARS), bank[0])
        assertEquals(TransactionObj(WHIP, 3), bank[1])
    }

    @Test
    fun `delete by id from an inventory removes plain copies first`() {
        val inv =
            inv(
                NormalStack,
                4,
                TransactionObj(WHIP, 1, VARS),
                TransactionObj(WHIP),
                TransactionObj(WHIP, 1, OTHER_VARS),
                TransactionObj(WHIP),
            )
        val results = transaction {
            val invTx = select(inv)
            delete {
                from = invTx
                obj = WHIP
                strictCount = 2
            }
        }
        assertTrue(results.success, results.toString())
        assertEquals(TransactionObj(WHIP, 1, VARS), inv[0])
        assertNull(inv[1])
        assertEquals(TransactionObj(WHIP, 1, OTHER_VARS), inv[2])
        assertNull(inv[3])
    }

    @Test
    fun `delete by id falls back to copies with vars when no plain copy is left`() {
        val inv = inv(NormalStack, 4, TransactionObj(WHIP, 1, VARS), TransactionObj(WHIP))
        val results = transaction {
            val invTx = select(inv)
            delete {
                from = invTx
                obj = WHIP
                strictCount = 2
            }
        }
        assertTrue(results.success, results.toString())
        assertNull(inv[0])
        assertNull(inv[1])
    }

    @Test
    fun `delete with a preferred slot takes that slot even when it has vars`() {
        val inv = inv(NormalStack, 4, TransactionObj(WHIP), TransactionObj(WHIP, 1, VARS))
        val results = transaction {
            val invTx = select(inv)
            delete {
                from = invTx
                obj = WHIP
                count = 1
                slot = 1
            }
        }
        assertTrue(results.success, results.toString())
        assertEquals(TransactionObj(WHIP), inv[0])
        assertNull(inv[1])
    }

    @Test
    fun `decrementing a stack with vars keeps its vars`() {
        // Only a placeholder fill can produce a stack with vars; the decrement must not drop them.
        val bank = inv(AlwaysStack, 4, TransactionObj(WHIP, 3, VARS))
        val results = transaction {
            val bankTx = select(bank)
            delete {
                from = bankTx
                obj = WHIP
                strictCount = 1
            }
        }
        assertTrue(results.success, results.toString())
        assertEquals(TransactionObj(WHIP, 2, VARS), bank[0])
    }

    @Test
    fun `only bit 31 set counts as having vars`() {
        val signBit = vars(Int.MIN_VALUE)
        assertTrue(TransactionObj(WHIP, vars = signBit).hasVars)

        val bank = inv(AlwaysStack, 4, TransactionObj(WHIP, 2))
        val results = transaction {
            val bankTx = select(bank)
            insert {
                into = bankTx
                obj = WHIP
                vars = signBit
            }
        }
        assertTrue(results.success, results.toString())
        assertEquals(TransactionObj(WHIP, 2), bank[0])
        assertEquals(TransactionObj(WHIP, 1, signBit), bank[1])
    }

    @Test
    fun `an item with only bit 31 set cannot be noted`() {
        val inv = inv(NormalStack, 4)
        val results = transaction {
            val invTx = select(inv)
            insert {
                into = invTx
                obj = WHIP
                vars = vars(Int.MIN_VALUE)
                cert = true
            }
        }
        assertEquals(TransactionResult.VarObjIncorrectlyHasCert, results.err)
    }

    @Test
    fun `withdrawing several items with vars from a bank keeps each item's vars`() {
        val bank =
            inv(
                AlwaysStack,
                8,
                TransactionObj(WHIP, 1, VARS),
                TransactionObj(WHIP, 50),
                TransactionObj(WHIP, 1, OTHER_VARS),
            )
        val inv = inv(NormalStack, 4)
        val results = transaction {
            val bankTx = select(bank)
            val invTx = select(inv)
            transfer {
                from = bankTx
                into = invTx
                fromSlot = 0
                count = 2
            }
        }
        assertTrue(results.success, results.toString())
        assertNull(bank[0])
        assertEquals(TransactionObj(WHIP, 50), bank[1])
        assertNull(bank[2])
        assertEquals(
            setOf(TransactionObj(WHIP, 1, VARS), TransactionObj(WHIP, 1, OTHER_VARS)),
            inv.filterNotNull().toSet(),
        )
    }

    @Test
    fun `depositing several items with vars keeps each item's vars`() {
        val inv =
            inv(
                NormalStack,
                4,
                TransactionObj(WHIP, 1, VARS),
                TransactionObj(WHIP, 1, OTHER_VARS),
                TransactionObj(WHIP, 1, THIRD_VARS),
            )
        val bank = inv(AlwaysStack, 8, TransactionObj(WHIP, 7))
        val results = transaction {
            val invTx = select(inv)
            val bankTx = select(bank)
            transfer {
                from = invTx
                into = bankTx
                fromSlot = 0
                count = 3
            }
        }
        assertTrue(results.success, results.toString())
        assertTrue(inv.all { it == null })
        assertEquals(TransactionObj(WHIP, 7), bank[0])
        assertEquals(
            setOf(
                TransactionObj(WHIP, 1, VARS),
                TransactionObj(WHIP, 1, OTHER_VARS),
                TransactionObj(WHIP, 1, THIRD_VARS),
            ),
            bank.filterNotNull().filter { it.hasVars }.toSet(),
        )
    }

    @Test
    fun `depositing plain items leaves copies with vars in place`() {
        val inv =
            inv(
                NormalStack,
                4,
                TransactionObj(WHIP),
                TransactionObj(WHIP, 1, VARS),
                TransactionObj(WHIP),
            )
        val bank = inv(AlwaysStack, 8)
        val results = transaction {
            val invTx = select(inv)
            val bankTx = select(bank)
            transfer {
                from = invTx
                into = bankTx
                fromSlot = 0
                count = Int.MAX_VALUE
            }
        }
        assertTrue(results.success, results.toString())
        assertNull(inv[0])
        assertEquals(TransactionObj(WHIP, 1, VARS), inv[1])
        assertNull(inv[2])
        assertEquals(TransactionObj(WHIP, 2), bank[0])
        assertNull(bank[1])
    }

    @Test
    fun `withdrawing from a plain bank stack ignores copies with vars`() {
        val bank = inv(AlwaysStack, 8, TransactionObj(WHIP, 1, VARS), TransactionObj(WHIP, 2))
        val inv = inv(NormalStack, 4)
        val results = transaction {
            val bankTx = select(bank)
            val invTx = select(inv)
            transfer {
                from = bankTx
                into = invTx
                fromSlot = 1
                count = Int.MAX_VALUE
            }
        }
        assertTrue(results.success, results.toString())
        assertEquals(TransactionObj(WHIP, 1, VARS), bank[0])
        assertNull(bank[1])
        assertEquals(listOf(TransactionObj(WHIP), TransactionObj(WHIP)), inv.filterNotNull())
    }

    private class Inv(val stackType: StackType, val objs: Array<TransactionObj?>) {
        operator fun get(slot: Int): TransactionObj? = objs[slot]

        fun all(predicate: (TransactionObj?) -> Boolean): Boolean = objs.all(predicate)

        fun filterNotNull(): List<TransactionObj> = objs.filterNotNull()
    }

    private fun inv(stackType: StackType, size: Int, vararg objs: TransactionObj): Inv {
        val array = arrayOfNulls<TransactionObj>(size)
        objs.copyInto(array)
        return Inv(stackType, array)
    }

    private fun Transaction<TransactionObj>.select(
        inv: Inv
    ): TransactionInventory<TransactionObj> {
        val image = Array(inv.objs.size) { inv.objs[it] }
        return register(TransactionInventory(inv.stackType, inv.objs, image))
    }

    private fun transaction(
        init: Transaction<TransactionObj>.() -> Unit
    ): TransactionResultList<TransactionObj> {
        val transaction = Transaction<TransactionObj>(input = { it }, output = { it })
        transaction.certLookup =
            mapOf(
                WHIP to TransactionObjTemplate(CERT_WHIP, 0),
                CERT_WHIP to TransactionObjTemplate(WHIP, CERT_TEMPLATE),
            )
        try {
            transaction.apply(init)
        } catch (_: TransactionCancellation) {}
        val results = transaction.results()
        if (results.success) {
            results.commitAll()
        }
        return results
    }

    private companion object {
        const val WHIP = 4151
        const val CERT_WHIP = 4152
        const val CERT_TEMPLATE = 799
        val VARS = vars(0x1234)
        val OTHER_VARS = vars(0x1235)
        val THIRD_VARS = vars(0x1236)

        @OptIn(UncheckedVarObj::class)
        fun vars(value: Int): ObjVars = ObjVars.EMPTY.with(0, value)
    }
}
