package org.rsmod.content.interfaces.bank

import org.rsmod.api.invtx.invTransaction
import org.rsmod.api.invtx.select
import org.rsmod.api.player.vars.intVarBit
import org.rsmod.content.interfaces.bank.util.BankDeposits
import org.rsmod.game.entity.Player
import org.rsmod.game.inv.Inventory

private var Player.bankMainTabSize by intVarBit("varbit.bank_tab_main")

/**
 * Moves the obj in [fromSlot] of [from] into the player's bank without needing protected access
 * to the bank interface. Stacks onto an existing entry or placeholder, otherwise takes the next
 * free slot at the end of the main tab. The move is one transaction; on `false` nothing moved.
 */
fun Player.bankAppend(from: Inventory, fromSlot: Int): Boolean {
    val obj = from[fromSlot] ?: return false
    val bank = invMap.getOrPut("inv.bank")
    val capacity = bankCapacity
    val existing = BankDeposits.stackSlot(bank, obj)
    val appendsToMain = existing == -1
    val slot =
        if (!appendsToMain) {
            existing
        } else {
            val mainFirst = BankTab.tabs.sumOf { vars[it.sizeVarBit] }
            val end = mainFirst + bankMainTabSize
            if (end >= capacity || bank[end] != null) {
                return false
            }
            end
        }

    val result =
        invTransaction(from, bank) {
            val fromInv = select(from)
            val bankInv = select(bank)
            transfer {
                this.from = fromInv
                this.into = bankInv
                this.fromSlot = fromSlot
                this.intoSlot = slot
                this.intoCapacity = capacity
                this.count = obj.count
                this.strict = true
            }
        }
    if (!result.success) {
        return false
    }

    if (appendsToMain) {
        bankMainTabSize += 1
    }
    return true
}
