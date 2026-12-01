package org.rsmod.content.other.itemaffixes

enum class AffixRarity(val id: Int, val maxPerKind: Int, val affixCount: IntRange) {
    Magic(id = 1, maxPerKind = 1, affixCount = 1..2),
    Rare(id = 2, maxPerKind = 3, affixCount = 4..6);

    companion object {
        operator fun get(id: Int): AffixRarity? = entries.firstOrNull { it.id == id }
    }
}

enum class AffixKind {
    Prefix,
    Suffix,
}

enum class AffixSlot {
    Weapon,
    Armour,
    Jewellery,
}

enum class AffixStat {
    MELEE_STRENGTH,
    RANGED_STRENGTH,
    MAGIC_DAMAGE,
    ALL_DEFENCE,
    MAGIC_DEFENCE,
    MELEE_ACCURACY,
    RANGED_ACCURACY,
    MAGIC_ACCURACY,
    PRAYER,
    INCREASED_DEFENCE,
    INCREASED_MELEE_STRENGTH,
    INCREASED_RANGED_STRENGTH,
}

data class Affix(
    val id: Int,
    val name: String,
    val kind: AffixKind,
    val stat: AffixStat,
    val text: String,
    val itemLevel: Int,
    val min: Int,
    val max: Int,
    val weight: Int,
    val slots: Set<AffixSlot>,
)

/** [roll] is a position in the affix's range, so retuning the range also retunes saved items. */
data class RolledAffix(val affix: Affix, val roll: Int) {
    val value: Int
        get() = affix.min + ((affix.max - affix.min + 1) * roll shr ROLL_BITS)

    val line: String
        get() = affix.text.replace("{v}", value.toString())

    companion object {
        private const val ROLL_BITS = 16
        const val MAX_ROLL = (1 shl ROLL_BITS) - 1
    }
}

data class ItemAffixes(
    val rarity: AffixRarity,
    val itemLevel: Int,
    val affixes: List<RolledAffix>,
) {
    fun count(kind: AffixKind): Int = affixes.count { it.affix.kind == kind }

    fun displayName(baseName: String): String {
        val prefix = affixes.firstOrNull { it.affix.kind == AffixKind.Prefix }?.affix?.name
        val suffix = affixes.firstOrNull { it.affix.kind == AffixKind.Suffix }?.affix?.name
        return listOfNotNull(prefix, baseName, suffix).joinToString(" ")
    }
}
