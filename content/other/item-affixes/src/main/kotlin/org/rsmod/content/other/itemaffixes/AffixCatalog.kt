package org.rsmod.content.other.itemaffixes

import dev.openrune.types.ItemServerType
import dev.openrune.util.Wearpos
import jakarta.inject.Inject
import org.rsmod.api.table.ItemAffixesRow

class AffixCatalog(val affixes: List<Affix>) {
    @Inject constructor() : this(ItemAffixesRow.all().map(::toAffix))

    private val byId: Map<Int, Affix> = affixes.associateBy(Affix::id)

    init {
        require(byId.size == affixes.size) { "Affix ids must be unique." }
    }

    operator fun get(id: Int): Affix? = byId[id]

    companion object {
        private fun toAffix(row: ItemAffixesRow): Affix =
            Affix(
                id = row.affixId,
                name = row.name,
                kind = AffixKind.entries.first { it.name.equals(row.kind, ignoreCase = true) },
                stat = AffixStat.valueOf(row.stat),
                text = row.text,
                itemLevel = row.itemLevel,
                min = row.min,
                max = row.max,
                weight = row.weight,
                slots =
                    row.slots.split(",").mapTo(hashSetOf()) { name ->
                        AffixSlot.entries.first { it.name.equals(name, ignoreCase = true) }
                    },
            )

        /** Returns null for an obj that cannot hold affixes. */
        fun slotOf(type: ItemServerType): AffixSlot? {
            if (!type.isEquipable || type.isStackable || type.isCert || type.isPlaceholder) {
                return null
            }
            return when (Wearpos[type.wearpos1]) {
                Wearpos.RightHand -> AffixSlot.Weapon
                Wearpos.Front,
                Wearpos.Ring -> AffixSlot.Jewellery
                Wearpos.Quiver,
                null -> null
                else -> AffixSlot.Armour
            }
        }
    }
}
