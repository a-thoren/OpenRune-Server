package org.rsmod.content.other.itemaffixes

import jakarta.inject.Inject
import org.rsmod.api.death.NpcDeathDropContext
import org.rsmod.api.death.NpcDeathDropHook
import org.rsmod.api.player.output.ClientScripts
import org.rsmod.game.inv.InvObj
import org.rsmod.objvars.ObjVars

/** Rolls affixes on equipment dropped by npcs. Off until an admin turns it on. */
class AffixDrops
@Inject
constructor(private val roller: AffixRoller, private val storage: AffixStorage) :
    NpcDeathDropHook {
    var enabled: Boolean = false

    override fun tryConsume(context: NpcDeathDropContext): Boolean {
        val npc = context.npc
        val slot = AffixCatalog.slotOf(context.dropType)
        if (!enabled || npc == null || slot == null) {
            return false
        }
        val item = roller.rollDrop(slot, npc.visType.combatLevel) ?: return false
        val obj = InvObj(context.dropType, vars = storage.write(ObjVars.EMPTY, item))
        val spawned = context.objRepo.add(obj, context.dropCoords, context.duration, context.hero)
        val lootTrackerEventId = context.lootTrackerEventId
        if (lootTrackerEventId != null) {
            ClientScripts.lootTrackerAddLoot(
                context.hero,
                npc.id,
                lootTrackerEventId,
                spawned.type,
                spawned.count,
            )
        }
        return true
    }
}
