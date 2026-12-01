package org.rsmod.content.other.itemaffixes

import jakarta.inject.Inject
import org.rsmod.game.vars.get
import org.rsmod.game.vars.with
import org.rsmod.objvars.ObjVars

class AffixStorage @Inject constructor(private val catalog: AffixCatalog) {
    fun read(vars: ObjVars): ItemAffixes? {
        if (vars.isEmpty()) {
            return null
        }
        val rarity = AffixRarity[vars["varobjbit.affix_rarity"]] ?: return null
        val rolled =
            SLOT_BITS.mapNotNull { (id, roll) ->
                catalog[vars[id]]?.let { RolledAffix(it, vars[roll]) }
            }
        return ItemAffixes(rarity, vars["varobjbit.affix_item_level"], rolled)
    }

    /** Replaces the affixes in [vars] and keeps every other var. A null [item] clears them. */
    fun write(vars: ObjVars, item: ItemAffixes?): ObjVars {
        val affixes = item?.affixes.orEmpty()
        require(affixes.size <= SLOT_BITS.size) { "Too many affixes: $item" }
        var result =
            vars.with("varobjbit.affix_rarity", item?.rarity?.id ?: 0)
                .with("varobjbit.affix_item_level", item?.itemLevel ?: 0)
        SLOT_BITS.forEachIndexed { index, (id, roll) ->
            val affix = affixes.getOrNull(index)
            result = result.with(id, affix?.affix?.id ?: 0).with(roll, affix?.roll ?: 0)
        }
        return result
    }

    private companion object {
        private val SLOT_BITS =
            listOf(
                "varobjbit.affix_1_id" to "varobjbit.affix_1_roll",
                "varobjbit.affix_2_id" to "varobjbit.affix_2_roll",
                "varobjbit.affix_3_id" to "varobjbit.affix_3_roll",
                "varobjbit.affix_4_id" to "varobjbit.affix_4_roll",
                "varobjbit.affix_5_id" to "varobjbit.affix_5_roll",
                "varobjbit.affix_6_id" to "varobjbit.affix_6_roll",
            )
    }
}
