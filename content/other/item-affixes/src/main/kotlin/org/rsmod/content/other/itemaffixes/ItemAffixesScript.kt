package org.rsmod.content.other.itemaffixes

import dev.or2.central.account.Rights
import jakarta.inject.Inject
import org.rsmod.api.player.output.mes
import org.rsmod.api.script.onCommand
import org.rsmod.api.script.onPlayerLogout
import org.rsmod.game.cheat.Cheat
import org.rsmod.game.entity.Player
import org.rsmod.game.inv.InvObj
import org.rsmod.game.type.getInvObj
import org.rsmod.plugin.scripts.PluginScript
import org.rsmod.plugin.scripts.ScriptContext

class ItemAffixesScript
@Inject
constructor(
    private val storage: AffixStorage,
    private val roller: AffixRoller,
    private val transmitter: AffixTransmitter,
    private val drops: AffixDrops,
) : PluginScript() {
    override fun ScriptContext.startup() {
        onPlayerLogout { transmitter.forget(player) }
        onCommand("affix") {
            desc = "Craft affixes on a held item"
            requiredRights = Rights.ADMINISTRATOR
            invalidArgs = USAGE
            cheat { craft(this) }
        }
        onCommand("affixdrops") {
            desc = "Toggle affixes on npc equipment drops"
            requiredRights = Rights.ADMINISTRATOR
            cheat {
                drops.enabled = !drops.enabled
                player.mes("Affix drops are ${if (drops.enabled) "on" else "off"}.")
            }
        }
    }

    private fun craft(cheat: Cheat) {
        val player = cheat.player
        val slot = cheat.args.getOrNull(1)?.toInt() ?: 0
        val itemLevel = cheat.args.getOrNull(2)?.toInt() ?: AffixRoller.MAX_ITEM_LEVEL
        val obj = player.inv.objs.getOrNull(slot)
        if (obj == null) {
            player.mes("There is no item in slot $slot.")
            return
        }
        if (player.isAccessProtected) {
            player.mes("You are busy.")
            return
        }
        val affixSlot = AffixCatalog.slotOf(getInvObj(obj))
        if (affixSlot == null || obj.count != 1) {
            player.mes("That item cannot hold affixes.")
            return
        }
        val item = storage.read(obj.vars)
        val crafted =
            when (cheat.args[0].lowercase()) {
                "magic" -> roller.roll(affixSlot, AffixRarity.Magic, itemLevel)
                "rare" -> roller.roll(affixSlot, AffixRarity.Rare, itemLevel)
                "add" -> item?.let { roller.add(affixSlot, it) }
                "remove" -> item?.let(roller::remove)
                "values" -> item?.let(roller::rerollValues)
                "upgrade" -> item?.let { roller.upgrade(affixSlot, it) }
                "clear" -> return player.replace(slot, obj, item = null)
                "show" -> return player.show(obj, item)
                else -> return player.mes(USAGE)
            }
        if (crafted == null) {
            player.mes("Nothing happens.")
        } else {
            player.replace(slot, obj, crafted)
        }
    }

    private fun Player.replace(slot: Int, obj: InvObj, item: ItemAffixes?) {
        val replacement = obj.copy(vars = storage.write(obj.vars, item))
        inv[slot] = replacement
        show(replacement, item)
    }

    private fun Player.show(obj: InvObj, item: ItemAffixes?) {
        val name = getInvObj(obj).name
        if (item == null) {
            mes("$name: no affixes.")
            return
        }
        mes("${item.displayName(name)} (${item.rarity.name}, item level ${item.itemLevel})")
        item.affixes.forEach { mes("- ${it.line} [${it.affix.name}]") }
    }

    private companion object {
        private const val USAGE =
            "Use as ::affix magic|rare|add|remove|values|upgrade|clear|show [slot] [item level]"
    }
}
