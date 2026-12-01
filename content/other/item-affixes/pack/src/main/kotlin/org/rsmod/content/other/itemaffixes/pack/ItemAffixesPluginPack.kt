package org.rsmod.content.other.itemaffixes.pack

import dev.openrune.definition.dbtables.DBTable
import dev.openrune.pack.PluginPack

class ItemAffixesPluginPack : PluginPack() {
    override fun dbTables(): List<DBTable> = listOf(ItemAffixesTable.affixes())
}
