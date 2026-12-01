package org.rsmod.content.other.itemaffixes

import jakarta.inject.Inject
import org.rsmod.api.player.bonus.WornBonusModifier
import org.rsmod.api.player.bonus.WornBonuses
import org.rsmod.game.entity.Player

class AffixBonuses @Inject constructor(private val storage: AffixStorage) : WornBonusModifier {
    override fun modify(player: Player, bonuses: WornBonuses.Bonuses): WornBonuses.Bonuses {
        val totals = hashMapOf<AffixStat, Int>()
        for (obj in player.worn.objs) {
            val item = obj?.let { storage.read(it.vars) } ?: continue
            for (rolled in item.affixes) {
                totals.merge(rolled.affix.stat, rolled.value, Int::plus)
            }
        }
        return if (totals.isEmpty()) bonuses else apply(bonuses, totals)
    }

    companion object {
        /** Magic damage bonuses are stored in tenths of a percent. */
        private const val MAGIC_DAMAGE_UNIT = 10

        /** Flat affixes from every worn item add up first, then the percentages scale the sum. */
        fun apply(
            base: WornBonuses.Bonuses,
            totals: Map<AffixStat, Int>,
        ): WornBonuses.Bonuses {
            fun total(stat: AffixStat): Int = totals[stat] ?: 0
            val melee = total(AffixStat.MELEE_ACCURACY)
            val defence = total(AffixStat.ALL_DEFENCE)
            val magicDefence = defence + total(AffixStat.MAGIC_DEFENCE)
            val moreDefence = total(AffixStat.INCREASED_DEFENCE)
            return base.copy(
                offStab = base.offStab + melee,
                offSlash = base.offSlash + melee,
                offCrush = base.offCrush + melee,
                offRange = base.offRange + total(AffixStat.RANGED_ACCURACY),
                offMagic = base.offMagic + total(AffixStat.MAGIC_ACCURACY),
                defStab = (base.defStab + defence).increased(moreDefence),
                defSlash = (base.defSlash + defence).increased(moreDefence),
                defCrush = (base.defCrush + defence).increased(moreDefence),
                defRange = (base.defRange + defence).increased(moreDefence),
                defMagic = (base.defMagic + magicDefence).increased(moreDefence),
                meleeStr =
                    (base.meleeStr + total(AffixStat.MELEE_STRENGTH))
                        .increased(total(AffixStat.INCREASED_MELEE_STRENGTH)),
                rangedStr =
                    (base.rangedStr + total(AffixStat.RANGED_STRENGTH))
                        .increased(total(AffixStat.INCREASED_RANGED_STRENGTH)),
                magicDmg = base.magicDmg + total(AffixStat.MAGIC_DAMAGE) * MAGIC_DAMAGE_UNIT,
                prayer = base.prayer + total(AffixStat.PRAYER),
            )
        }

        /** A penalty is left alone: an "increased" affix never makes a bonus worse. */
        private fun Int.increased(percent: Int): Int =
            if (this <= 0) this else this * (100 + percent) / 100
    }
}
