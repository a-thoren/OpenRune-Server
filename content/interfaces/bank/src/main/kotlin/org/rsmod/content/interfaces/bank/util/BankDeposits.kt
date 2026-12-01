package org.rsmod.content.interfaces.bank.util

import org.rsmod.game.inv.InvObj
import org.rsmod.game.inv.Inventory
import org.rsmod.game.type.getInvObj
import org.rsmod.game.type.placeholder
import org.rsmod.game.type.uncert
import org.rsmod.game.type.untransform

/** An obj with vars never stacks, so it only ever reuses a placeholder. */
object BankDeposits {
    /** The slot that [obj] stacks onto or fills when deposited, or -1 if it needs a new one. */
    fun stackSlot(bank: Inventory, obj: InvObj): Int {
        val type = uncert(getInvObj(obj))
        val stack =
            if (obj.vars.isEmpty()) {
                bank.indexOfFirst { it != null && it.id == type.id && it.vars.isEmpty() }
            } else {
                -1
            }
        if (stack != -1 || !type.hasPlaceholder) {
            return stack
        }
        val placeholder = placeholder(type).id
        return bank.indexOfFirst { it != null && it.id == placeholder }
    }

    /** How many new slots it takes to deposit all of [objs], plain objs first. */
    fun required(bank: Inventory, objs: List<InvObj>): Int {
        val stacks = hashSetOf<Int>()
        for (obj in bank) {
            if (obj != null && obj.vars.isEmpty()) {
                stacks += obj.id
            }
        }
        var required = 0
        for (obj in objs.sortedBy { it.vars.isNotEmpty() }) {
            val type = untransform(uncert(getInvObj(obj)))
            if (obj.vars.isEmpty() && type.id in stacks) {
                continue
            }
            val filled = type.hasPlaceholder && stacks.remove(placeholder(type).id)
            if (!filled) {
                required++
            }
            if (obj.vars.isEmpty()) {
                stacks += type.id
            }
        }
        return required
    }
}
