package org.rsmod.content.interfaces.bank

import dev.openrune.ServerCacheManager
import dev.openrune.rscm.RSCM.asRSCM
import org.junit.jupiter.api.AfterAll
import org.junit.jupiter.api.Assertions.assertEquals
import org.junit.jupiter.api.Assertions.assertFalse
import org.junit.jupiter.api.Assertions.assertNull
import org.junit.jupiter.api.Assertions.assertTrue
import org.junit.jupiter.api.BeforeAll
import org.junit.jupiter.api.Test
import org.junit.jupiter.api.parallel.Execution
import org.junit.jupiter.api.parallel.ExecutionMode
import org.junit.jupiter.api.parallel.ResourceLock
import org.rsmod.annotations.InternalApi
import org.rsmod.api.inv.storage.PlayerItemStorage
import org.rsmod.api.invtx.InvTransactionsScript
import org.rsmod.api.player.vars.VarPlayerIntMapSetter
import org.rsmod.content.interfaces.bank.util.BankDeposits
import org.rsmod.events.EventBus
import org.rsmod.game.cheat.CheatCommandMap
import org.rsmod.game.entity.Player
import org.rsmod.game.inv.InvObj
import org.rsmod.game.inv.InvVirtualStorageHolder
import org.rsmod.game.inv.Inventory
import org.rsmod.game.queue.EngineQueueCache
import org.rsmod.game.type.getInvObj
import org.rsmod.game.type.placeholder
import org.rsmod.game.vars.legacyObjVars
import org.rsmod.plugin.scripts.ScriptContext

@Execution(ExecutionMode.SAME_THREAD)
@ResourceLock("ServerCacheManager")
class BankDepositsTest {
    private val plain = InvObj(SWORD)
    private val marked = InvObj(SWORD, 1, legacyObjVars(5))
    private val placeholder = InvObj(placeholder(getInvObj(plain)))
    private val player =
        Player().apply {
            inv =
                Inventory(
                    checkNotNull(ServerCacheManager.getInventory("inv.inv".asRSCM())),
                    arrayOfNulls(28),
                )
        }
    private val bank: Inventory
        get() = player.invMap.getOrPut("inv.bank")

    init {
        player.setVarBit("varbit.bank_capacity", 400)
    }

    @Test
    fun `an obj with vars never stacks but fills a placeholder`() {
        bank[0] = plain.copy(count = 5)
        assertEquals(0, BankDeposits.stackSlot(bank, plain))
        assertEquals(-1, BankDeposits.stackSlot(bank, marked))
        bank[1] = marked
        bank[0] = null
        assertEquals(-1, BankDeposits.stackSlot(bank, plain))
        bank[2] = placeholder
        assertEquals(2, BankDeposits.stackSlot(bank, plain))
        assertEquals(2, BankDeposits.stackSlot(bank, marked))
    }

    @Test
    fun `each obj with vars needs its own slot and plain objs share one`() {
        val objs = listOf(marked, plain, plain, marked.copy(vars = legacyObjVars(6)))
        assertEquals(3, BankDeposits.required(bank, objs))
        bank[0] = plain
        assertEquals(2, BankDeposits.required(bank, objs))
        bank[0] = placeholder
        assertEquals(2, BankDeposits.required(bank, objs))
        bank[0] = marked
        assertEquals(3, BankDeposits.required(bank, objs))
    }

    @Test
    fun `appending an obj with vars beside a plain stack grows the main tab`() {
        bank[0] = plain.copy(count = 5)
        player.setVarBit("varbit.bank_tab_main", 1)
        player.inv[3] = marked
        assertTrue(player.bankAppend(player.inv, 3))
        assertNull(player.inv[3])
        assertEquals(plain.copy(count = 5), bank[0])
        assertEquals(marked, bank[1])
        assertEquals(2, player.vars["varbit.bank_tab_main"])
    }

    @Test
    fun `a full bank refuses the obj with vars and moves nothing`() {
        assertEquals(400, player.bankCapacity)
        for (slot in 0 until player.bankCapacity) bank[slot] = InvObj("obj.logs")
        bank[0] = plain
        player.setVarBit("varbit.bank_tab_main", player.bankCapacity)
        player.inv[0] = marked
        assertFalse(player.bankAppend(player.inv, 0))
        assertEquals(marked, player.inv[0])
        assertEquals(plain, bank[0])
    }

    private fun Player.setVarBit(name: String, value: Int) {
        VarPlayerIntMapSetter.set(this, name, value)
    }

    companion object {
        private const val SWORD = "obj.bronze_sword"
        private val restored = mutableListOf<() -> Unit>()

        @JvmStatic
        @BeforeAll
        @OptIn(InternalApi::class)
        fun cache() {
            ServerCacheManager.init(242).close()
            val fields =
                listOf(
                    "org.rsmod.api.invtx.InvTransactionsScriptKt" to "cachedInventoryTransactions",
                    "org.rsmod.api.invtx.VirtualInvTransactionsKt" to "cachedPlayerItemStorage",
                )
            for ((owner, name) in fields) {
                val field =
                    Class.forName(owner).getDeclaredField(name).apply { isAccessible = true }
                val old = field.get(null)
                restored += { field.set(null, old) }
            }
            val oldStorage = InvVirtualStorageHolder.instance
            restored += { InvVirtualStorageHolder.instance = oldStorage }
            with(InvTransactionsScript(PlayerItemStorage(emptySet()))) {
                ScriptContext(EventBus(), CheatCommandMap(), EngineQueueCache()).startup()
            }
        }

        @JvmStatic
        @AfterAll
        fun restore() {
            restored.asReversed().forEach { it() }
            restored.clear()
        }
    }
}
