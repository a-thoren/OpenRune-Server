package org.rsmod.content.other.itemaffixes

import org.rsmod.api.death.NpcDeathDropHook
import org.rsmod.api.player.bonus.WornBonusModifier
import org.rsmod.api.player.hook.PlayerInvUpdateHook
import org.rsmod.plugin.module.PluginModule

class ItemAffixesModule : PluginModule() {
    override fun bind() {
        bindInstance<AffixCatalog>()
        bindInstance<AffixTransmitter>()
        bindInstance<AffixDrops>()
        addSetBinding<PlayerInvUpdateHook>(AffixTransmitter::class.java)
        addSetBinding<WornBonusModifier>(AffixBonuses::class.java)
        addSetBinding<NpcDeathDropHook>(AffixDrops::class.java)
    }
}
