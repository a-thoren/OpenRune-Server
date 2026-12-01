package org.rsmod.content.other.itemaffixes

import dev.openrune.rscm.RSCM.asRSCM
import dev.openrune.rscm.RSCMType
import jakarta.inject.Inject
import java.util.IdentityHashMap
import org.rsmod.api.player.hook.PlayerInvUpdateHook
import org.rsmod.api.player.output.runClientScript
import org.rsmod.game.entity.Player
import org.rsmod.game.inv.InvObj
import org.rsmod.game.inv.Inventory
import org.rsmod.game.type.getInvObj

/** Sends the slots whose affixes differ from what the player's client was last told. */
class AffixTransmitter @Inject constructor(private val storage: AffixStorage) :
    PlayerInvUpdateHook {
    private val sentByPlayer = IdentityHashMap<Player, MutableMap<Int, Map<Int, InvObj>>>()

    override fun onInvUpdated(player: Player, inv: Inventory) {
        val current = affixedSlots(inv)
        val previous = sentByPlayer[player]?.get(inv.type.id)
        if (current == previous || (previous == null && current.isEmpty())) {
            return
        }
        sentByPlayer.getOrPut(player, ::hashMapOf)[inv.type.id] = current
        val entries = changes(previous.orEmpty(), current)
        val script = "clientscript.item_affix_update".asRSCM(RSCMType.CLIENTSCRIPT)
        for (payload in AffixPayload.encode(inv.type.id, reset = previous == null, entries)) {
            player.runClientScript(script, payload)
        }
    }

    fun forget(player: Player) {
        sentByPlayer.remove(player)
    }

    private fun affixedSlots(inv: Inventory): Map<Int, InvObj> {
        val slots = linkedMapOf<Int, InvObj>()
        for (slot in inv.objs.indices) {
            val obj = inv.objs[slot] ?: continue
            if (storage.read(obj.vars) != null) {
                slots[slot] = obj
            }
        }
        return slots
    }

    private fun changes(previous: Map<Int, InvObj>, current: Map<Int, InvObj>): List<AffixEntry> {
        val cleared = (previous.keys - current.keys).map { AffixEntry(it, item = null) }
        val updated = current.filter { (slot, obj) -> previous[slot] != obj }
        return cleared + updated.map { (slot, obj) -> AffixEntry(slot, describe(obj)) }
    }

    private fun describe(obj: InvObj): AffixEntry.Item? {
        val item = storage.read(obj.vars) ?: return null
        return AffixEntry.Item(
            obj = obj.id,
            rarity = item.rarity.id,
            itemLevel = item.itemLevel,
            name = item.displayName(getInvObj(obj).name),
            lines = item.affixes.map(RolledAffix::line),
        )
    }
}
