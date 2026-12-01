package org.rsmod.content.other.itemaffixes

import jakarta.inject.Inject
import org.rsmod.api.random.GameRandom

/** Every operation returns null when it cannot apply. */
class AffixRoller
@Inject
constructor(private val catalog: AffixCatalog, private val random: GameRandom) {
    fun roll(slot: AffixSlot, rarity: AffixRarity, itemLevel: Int): ItemAffixes? {
        val level = itemLevel.coerceIn(1, MAX_ITEM_LEVEL)
        val count = random.of(rarity.affixCount.first, rarity.affixCount.last)
        var item = ItemAffixes(rarity, level, emptyList())
        repeat(count) { item = add(slot, item) ?: item }
        return item.takeIf { it.affixes.isNotEmpty() }
    }

    fun rollDrop(slot: AffixSlot, itemLevel: Int): ItemAffixes? {
        val roll = random.of(DROP_ROLL)
        return when {
            roll < RARE_DROPS -> roll(slot, AffixRarity.Rare, itemLevel)
            roll < RARE_DROPS + MAGIC_DROPS -> roll(slot, AffixRarity.Magic, itemLevel)
            else -> null
        }
    }

    fun add(slot: AffixSlot, item: ItemAffixes): ItemAffixes? {
        val pool = catalog.affixes.filter { it.canRollOn(slot, item) }
        val total = pool.sumOf(Affix::weight)
        if (total == 0) {
            return null
        }
        var pick = random.of(total)
        val affix =
            pool.first {
                pick -= it.weight
                pick < 0
            }
        return item.copy(affixes = item.affixes + RolledAffix(affix, rollValue()))
    }

    /** Raises a magic item to rare, keeping its affixes and adding one. */
    fun upgrade(slot: AffixSlot, item: ItemAffixes): ItemAffixes? =
        if (item.rarity == AffixRarity.Magic) {
            add(slot, item.copy(rarity = AffixRarity.Rare))
        } else {
            null
        }

    fun remove(item: ItemAffixes): ItemAffixes? {
        if (item.affixes.isEmpty()) {
            return null
        }
        val removed = random.of(item.affixes.size)
        return item.copy(affixes = item.affixes.filterIndexed { index, _ -> index != removed })
    }

    fun rerollValues(item: ItemAffixes): ItemAffixes? =
        if (item.affixes.isEmpty()) {
            null
        } else {
            item.copy(affixes = item.affixes.map { it.copy(roll = rollValue()) })
        }

    private fun Affix.canRollOn(slot: AffixSlot, item: ItemAffixes): Boolean =
        slot in slots &&
            itemLevel <= item.itemLevel &&
            item.count(kind) < item.rarity.maxPerKind &&
            item.affixes.none { it.affix.stat == stat }

    private fun rollValue(): Int = random.of(0, RolledAffix.MAX_ROLL)

    companion object {
        const val MAX_ITEM_LEVEL = 100
        private const val DROP_ROLL = 100
        private const val RARE_DROPS = 8
        private const val MAGIC_DROPS = 22
    }
}
