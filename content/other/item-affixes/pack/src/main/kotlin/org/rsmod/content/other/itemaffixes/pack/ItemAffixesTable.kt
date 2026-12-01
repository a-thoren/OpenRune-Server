package org.rsmod.content.other.itemaffixes.pack

import dev.openrune.definition.dbtables.DBRowBuilder
import dev.openrune.definition.dbtables.dbTable
import dev.openrune.definition.util.VarType

object ItemAffixesTable {
    const val AFFIX_ID = 0
    const val NAME = 1
    const val KIND = 2
    const val STAT = 3
    const val TEXT = 4
    const val ITEM_LEVEL = 5
    const val MIN = 6
    const val MAX = 7
    const val WEIGHT = 8
    const val SLOTS = 9

    /**
     * Saved items hold [AFFIX_ID] and a position within [MIN]..[MAX], so an id must never be reused
     * for a different affix. Affixes with the same [STAT] are tiers of each other, and an item only
     * ever rolls one of them.
     */
    fun affixes() =
        dbTable("dbtable.item_affixes", serverOnly = true) {
            column("affix_id", AFFIX_ID, VarType.INT)
            column("name", NAME, VarType.STRING)
            column("kind", KIND, VarType.STRING)
            column("stat", STAT, VarType.STRING)
            column("text", TEXT, VarType.STRING)
            column("item_level", ITEM_LEVEL, VarType.INT)
            column("min", MIN, VarType.INT)
            column("max", MAX, VarType.INT)
            column("weight", WEIGHT, VarType.INT)
            column("slots", SLOTS, VarType.STRING)
            row("dbrow.item_affix_oxhide") {
                affix(1, "Oxhide", "prefix", "MELEE_STRENGTH", "+{v} melee strength")
                tier(itemLevel = 1, min = 1, max = 2, weight = 1000)
                column(SLOTS, "weapon,jewellery")
            }
            row("dbrow.item_affix_giantkin") {
                affix(2, "Giantkin", "prefix", "MELEE_STRENGTH", "+{v} melee strength")
                tier(itemLevel = 40, min = 3, max = 5, weight = 500)
                column(SLOTS, "weapon,jewellery")
            }
            row("dbrow.item_affix_dragonsblood") {
                affix(3, "Dragonsblood", "prefix", "MELEE_STRENGTH", "+{v} melee strength")
                tier(itemLevel = 75, min = 6, max = 8, weight = 200)
                column(SLOTS, "weapon,jewellery")
            }
            row("dbrow.item_affix_taut") {
                affix(4, "Taut", "prefix", "RANGED_STRENGTH", "+{v} ranged strength")
                tier(itemLevel = 1, min = 1, max = 2, weight = 1000)
                column(SLOTS, "weapon,jewellery")
            }
            row("dbrow.item_affix_longflight") {
                affix(5, "Longflight", "prefix", "RANGED_STRENGTH", "+{v} ranged strength")
                tier(itemLevel = 40, min = 3, max = 5, weight = 500)
                column(SLOTS, "weapon,jewellery")
            }
            row("dbrow.item_affix_skypiercing") {
                affix(6, "Skypiercing", "prefix", "RANGED_STRENGTH", "+{v} ranged strength")
                tier(itemLevel = 75, min = 6, max = 8, weight = 200)
                column(SLOTS, "weapon,jewellery")
            }
            row("dbrow.item_affix_glimmering") {
                affix(7, "Glimmering", "prefix", "MAGIC_DAMAGE", "+{v}% magic damage")
                tier(itemLevel = 1, min = 1, max = 1, weight = 1000)
                column(SLOTS, "weapon,jewellery")
            }
            row("dbrow.item_affix_runelit") {
                affix(8, "Runelit", "prefix", "MAGIC_DAMAGE", "+{v}% magic damage")
                tier(itemLevel = 40, min = 2, max = 3, weight = 500)
                column(SLOTS, "weapon,jewellery")
            }
            row("dbrow.item_affix_starforged") {
                affix(9, "Starforged", "prefix", "MAGIC_DAMAGE", "+{v}% magic damage")
                tier(itemLevel = 75, min = 4, max = 5, weight = 200)
                column(SLOTS, "weapon,jewellery")
            }
            row("dbrow.item_affix_banded") {
                affix(10, "Banded", "prefix", "ALL_DEFENCE", "+{v} to all defences")
                tier(itemLevel = 1, min = 2, max = 5, weight = 1000)
                column(SLOTS, "armour")
            }
            row("dbrow.item_affix_rampart") {
                affix(11, "Rampart", "prefix", "ALL_DEFENCE", "+{v} to all defences")
                tier(itemLevel = 40, min = 6, max = 11, weight = 500)
                column(SLOTS, "armour")
            }
            row("dbrow.item_affix_mountainborn") {
                affix(12, "Mountainborn", "prefix", "ALL_DEFENCE", "+{v} to all defences")
                tier(itemLevel = 75, min = 12, max = 18, weight = 200)
                column(SLOTS, "armour")
            }
            row("dbrow.item_affix_annealed") {
                affix(13, "Annealed", "prefix", "INCREASED_DEFENCE", "{v}% increased defences")
                tier(itemLevel = 10, min = 1, max = 2, weight = 800)
                column(SLOTS, "armour,jewellery")
            }
            row("dbrow.item_affix_garrison") {
                affix(14, "Garrison", "prefix", "INCREASED_DEFENCE", "{v}% increased defences")
                tier(itemLevel = 50, min = 3, max = 4, weight = 400)
                column(SLOTS, "armour,jewellery")
            }
            row("dbrow.item_affix_colossal") {
                affix(15, "Colossal", "prefix", "INCREASED_DEFENCE", "{v}% increased defences")
                tier(itemLevel = 80, min = 5, max = 7, weight = 150)
                column(SLOTS, "armour,jewellery")
            }
            row("dbrow.item_affix_weighty") {
                affix(16, "Weighty", "prefix", "INCREASED_MELEE_STRENGTH", "{v}% increased melee strength")
                tier(itemLevel = 10, min = 1, max = 2, weight = 800)
                column(SLOTS, "weapon,armour")
            }
            row("dbrow.item_affix_warborn") {
                affix(17, "Warborn", "prefix", "INCREASED_MELEE_STRENGTH", "{v}% increased melee strength")
                tier(itemLevel = 50, min = 3, max = 4, weight = 400)
                column(SLOTS, "weapon,armour")
            }
            row("dbrow.item_affix_earthshaking") {
                affix(18, "Earthshaking", "prefix", "INCREASED_MELEE_STRENGTH", "{v}% increased melee strength")
                tier(itemLevel = 80, min = 5, max = 6, weight = 150)
                column(SLOTS, "weapon,armour")
            }
            row("dbrow.item_affix_fletched") {
                affix(19, "Fletched", "prefix", "INCREASED_RANGED_STRENGTH", "{v}% increased ranged strength")
                tier(itemLevel = 10, min = 1, max = 2, weight = 800)
                column(SLOTS, "weapon,armour")
            }
            row("dbrow.item_affix_hawkeyed") {
                affix(20, "Hawkeyed", "prefix", "INCREASED_RANGED_STRENGTH", "{v}% increased ranged strength")
                tier(itemLevel = 50, min = 3, max = 4, weight = 400)
                column(SLOTS, "weapon,armour")
            }
            row("dbrow.item_affix_stormstrung") {
                affix(21, "Stormstrung", "prefix", "INCREASED_RANGED_STRENGTH", "{v}% increased ranged strength")
                tier(itemLevel = 80, min = 5, max = 6, weight = 150)
                column(SLOTS, "weapon,armour")
            }
            row("dbrow.item_affix_of_sparring") {
                affix(22, "of Sparring", "suffix", "MELEE_ACCURACY", "+{v} melee accuracy")
                tier(itemLevel = 1, min = 2, max = 5, weight = 1000)
                column(SLOTS, "weapon,armour,jewellery")
            }
            row("dbrow.item_affix_of_duels") {
                affix(23, "of Duels", "suffix", "MELEE_ACCURACY", "+{v} melee accuracy")
                tier(itemLevel = 40, min = 6, max = 11, weight = 500)
                column(SLOTS, "weapon,armour,jewellery")
            }
            row("dbrow.item_affix_of_champions") {
                affix(24, "of Champions", "suffix", "MELEE_ACCURACY", "+{v} melee accuracy")
                tier(itemLevel = 75, min = 12, max = 16, weight = 200)
                column(SLOTS, "weapon,armour,jewellery")
            }
            row("dbrow.item_affix_of_marksmen") {
                affix(25, "of Marksmen", "suffix", "RANGED_ACCURACY", "+{v} ranged accuracy")
                tier(itemLevel = 1, min = 2, max = 5, weight = 1000)
                column(SLOTS, "weapon,armour,jewellery")
            }
            row("dbrow.item_affix_of_hawks") {
                affix(26, "of Hawks", "suffix", "RANGED_ACCURACY", "+{v} ranged accuracy")
                tier(itemLevel = 40, min = 6, max = 11, weight = 500)
                column(SLOTS, "weapon,armour,jewellery")
            }
            row("dbrow.item_affix_of_the_comet") {
                affix(27, "of the Comet", "suffix", "RANGED_ACCURACY", "+{v} ranged accuracy")
                tier(itemLevel = 75, min = 12, max = 16, weight = 200)
                column(SLOTS, "weapon,armour,jewellery")
            }
            row("dbrow.item_affix_of_study") {
                affix(28, "of Study", "suffix", "MAGIC_ACCURACY", "+{v} magic accuracy")
                tier(itemLevel = 1, min = 2, max = 5, weight = 1000)
                column(SLOTS, "weapon,armour,jewellery")
            }
            row("dbrow.item_affix_of_scholars") {
                affix(29, "of Scholars", "suffix", "MAGIC_ACCURACY", "+{v} magic accuracy")
                tier(itemLevel = 40, min = 6, max = 11, weight = 500)
                column(SLOTS, "weapon,armour,jewellery")
            }
            row("dbrow.item_affix_of_the_archive") {
                affix(30, "of the Archive", "suffix", "MAGIC_ACCURACY", "+{v} magic accuracy")
                tier(itemLevel = 75, min = 12, max = 16, weight = 200)
                column(SLOTS, "weapon,armour,jewellery")
            }
            row("dbrow.item_affix_of_salt") {
                affix(31, "of Salt", "suffix", "MAGIC_DEFENCE", "+{v} magic defence")
                tier(itemLevel = 1, min = 3, max = 7, weight = 1000)
                column(SLOTS, "armour,jewellery")
            }
            row("dbrow.item_affix_of_wards") {
                affix(32, "of Wards", "suffix", "MAGIC_DEFENCE", "+{v} magic defence")
                tier(itemLevel = 40, min = 8, max = 14, weight = 500)
                column(SLOTS, "armour,jewellery")
            }
            row("dbrow.item_affix_of_the_null") {
                affix(33, "of the Null", "suffix", "MAGIC_DEFENCE", "+{v} magic defence")
                tier(itemLevel = 75, min = 15, max = 20, weight = 200)
                column(SLOTS, "armour,jewellery")
            }
            row("dbrow.item_affix_of_devotion") {
                affix(34, "of Devotion", "suffix", "PRAYER", "+{v} prayer bonus")
                tier(itemLevel = 1, min = 1, max = 1, weight = 600)
                column(SLOTS, "weapon,armour,jewellery")
            }
            row("dbrow.item_affix_of_the_abbey") {
                affix(35, "of the Abbey", "suffix", "PRAYER", "+{v} prayer bonus")
                tier(itemLevel = 45, min = 2, max = 2, weight = 300)
                column(SLOTS, "weapon,armour,jewellery")
            }
            row("dbrow.item_affix_of_saints") {
                affix(36, "of Saints", "suffix", "PRAYER", "+{v} prayer bonus")
                tier(itemLevel = 80, min = 3, max = 4, weight = 100)
                column(SLOTS, "weapon,armour,jewellery")
            }
        }

    private fun DBRowBuilder.affix(
        id: Int,
        name: String,
        kind: String,
        stat: String,
        text: String,
    ) {
        column(AFFIX_ID, id)
        column(NAME, name)
        column(KIND, kind)
        column(STAT, stat)
        column(TEXT, text)
    }

    private fun DBRowBuilder.tier(itemLevel: Int, min: Int, max: Int, weight: Int) {
        column(ITEM_LEVEL, itemLevel)
        column(MIN, min)
        column(MAX, max)
        column(WEIGHT, weight)
    }
}
