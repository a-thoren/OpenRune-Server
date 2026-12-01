package org.rsmod.content.other.itemaffixes

import dev.openrune.ServerCacheManager
import dev.openrune.rscm.RSCM.asRSCM
import dev.openrune.types.ItemServerType
import java.nio.file.Files
import java.nio.file.Path
import net.rsprot.protocol.game.outgoing.misc.player.RunClientScript
import org.junit.jupiter.api.AfterAll
import org.junit.jupiter.api.Assertions.assertEquals
import org.junit.jupiter.api.Assertions.assertFalse
import org.junit.jupiter.api.Assertions.assertNull
import org.junit.jupiter.api.Assertions.assertTrue
import org.junit.jupiter.api.BeforeAll
import org.junit.jupiter.api.Test
import org.junit.jupiter.api.parallel.Execution
import org.junit.jupiter.api.parallel.ExecutionMode
import org.junit.jupiter.api.parallel.ResourceLock
import org.rsmod.annotations.InternalApi
import org.rsmod.api.inv.storage.PlayerItemStorage
import org.rsmod.api.invtx.InvTransactionsScript
import org.rsmod.api.invtx.invAdd
import org.rsmod.api.player.bonus.WornBonuses
import org.rsmod.api.random.DefaultGameRandom
import org.rsmod.api.registry.obj.ObjRegistry
import org.rsmod.api.registry.zone.ZoneUpdateMap
import org.rsmod.api.testing.capture.CaptureClient
import org.rsmod.events.EventBus
import org.rsmod.game.cheat.CheatCommandMap
import org.rsmod.game.entity.Player
import org.rsmod.game.inv.InvObj
import org.rsmod.game.inv.InvVirtualStorageHolder
import org.rsmod.game.inv.Inventory
import org.rsmod.game.obj.Obj
import org.rsmod.game.queue.EngineQueueCache
import org.rsmod.game.vars.legacyObjVars
import org.rsmod.map.CoordGrid
import org.rsmod.objvars.ObjVars
import org.rsmod.plugin.scripts.ScriptContext

@Execution(ExecutionMode.SAME_THREAD)
@ResourceLock("ServerCacheManager")
class ItemAffixesTest {
    private val catalog = AffixCatalog()
    private val storage = AffixStorage(catalog)
    private val client = CaptureClient()

    @OptIn(InternalApi::class)
    private val player =
        Player().apply {
            client = this@ItemAffixesTest.client
            uuid = 4321L
            observerUUID = uuid
            slotId = 1
            assignUid()
            inv = inventory("inv.inv", 28)
            worn = inventory("inv.worn", 14)
        }

    @Test
    fun `every rolled item obeys the rarity, level, slot and one-tier-per-stat limits`() {
        val roller = AffixRoller(catalog, DefaultGameRandom(seed = 1))
        for (slot in AffixSlot.entries) {
            for (rarity in AffixRarity.entries) {
                for (level in listOf(1, 40, 75, 100)) {
                    repeat(200) {
                        val item = roller.roll(slot, rarity, level)!!
                        assertTrue(item.affixes.size <= rarity.affixCount.last)
                        assertTrue(AffixKind.entries.all { item.count(it) <= rarity.maxPerKind })
                        assertTrue(item.affixes.all { slot in it.affix.slots })
                        assertTrue(item.affixes.all { it.affix.itemLevel <= level })
                        assertEquals(
                            item.affixes.size,
                            item.affixes.distinctBy { it.affix.stat }.size,
                        )
                        assertEquals(item, storage.read(storage.write(ObjVars.EMPTY, item)))
                    }
                }
            }
        }
    }

    @Test
    fun `the lowest and highest rolls give the ends of the range`() {
        for (affix in catalog.affixes) {
            assertEquals(affix.min, RolledAffix(affix, 0).value)
            assertEquals(affix.max, RolledAffix(affix, RolledAffix.MAX_ROLL).value)
        }
    }

    @Test
    fun `a full item takes no more affixes and only magic items upgrade`() {
        val roller = AffixRoller(catalog, DefaultGameRandom(seed = 2))
        var item = ItemAffixes(AffixRarity.Magic, 100, emptyList())
        while (true) {
            item = roller.add(AffixSlot.Weapon, item) ?: break
        }
        assertEquals(2, item.affixes.size)
        val rare = roller.upgrade(AffixSlot.Weapon, item)!!
        assertEquals(item.affixes, rare.affixes.take(2))
        assertEquals(3, rare.affixes.size)
        assertNull(roller.upgrade(AffixSlot.Weapon, rare))
        assertEquals(2, roller.remove(rare)!!.affixes.size)
        assertNull(roller.remove(item.copy(affixes = emptyList())))
    }

    @Test
    fun `affixes leave an item's charges alone and clear completely`() {
        val charged = legacyObjVars(77)
        val affixed = storage.write(charged, rare())
        assertEquals(rare(), storage.read(affixed))
        assertEquals(charged, storage.write(affixed, null))
        assertNull(storage.read(charged))
    }

    @Test
    fun `worn affixes add flat bonuses before scaling and never scale a penalty`() {
        val base = WornBonuses(emptySet()).calculate(player)
        val totals =
            mapOf(
                AffixStat.MELEE_STRENGTH to 10,
                AffixStat.INCREASED_MELEE_STRENGTH to 50,
                AffixStat.INCREASED_DEFENCE to 50,
                AffixStat.MAGIC_DEFENCE to 4,
                AffixStat.MAGIC_DAMAGE to 2,
            )
        val start = base.copy(meleeStr = 90, defStab = -20, defSlash = 20, defMagic = 6)
        val result = AffixBonuses.apply(start, totals)
        assertEquals(150, result.meleeStr)
        assertEquals(-20, result.defStab)
        assertEquals(30, result.defSlash)
        assertEquals(15, result.defMagic)
        assertEquals(base.magicDmg + 20, result.magicDmg)
    }

    @Test
    fun `only worn items count towards bonuses`() {
        val bonuses = WornBonuses(setOf(AffixBonuses(storage)))
        val plain = bonuses.calculate(player)
        player.inv[0] = affixedSword()
        assertEquals(plain, bonuses.calculate(player))
        player.worn[3] = InvObj(SWORD)
        val withSword = bonuses.calculate(player)
        player.worn[3] = affixedSword()
        val affixed = bonuses.calculate(player)
        assertEquals(withSword.meleeStr + 2, affixed.meleeStr)
        assertEquals(withSword.prayer + 1, affixed.prayer)
    }

    @Test
    fun `an affixed item keeps its affixes on the ground and when picked up`() {
        val registry = ObjRegistry(ZoneUpdateMap())
        val dropped = Obj.fromOwner(player, TILE, affixedSword())
        registry.add(dropped)
        registry.add(Obj.fromOwner(player, TILE, SWORD, 1))
        val ground = registry.findAll(TILE).toList()
        assertEquals(2, ground.size)
        for (obj in ground) {
            assertTrue(player.invAdd(player.inv, obj.type, obj.count, obj.vars).success)
            registry.del(obj)
        }
        val held = player.inv.filterNotNull { true }
        assertEquals(2, held.size)
        assertEquals(setOf(affixedSword(), InvObj(SWORD)), held.toSet())
        assertTrue(registry.findAll(TILE).none())
    }

    @Test
    fun `a full inventory leaves the affixed item untouched`() {
        for (slot in 0 until 28) player.inv[slot] = InvObj(SWORD)
        val before = player.inv.objs.toList()
        val vars = affixedSword().vars
        assertTrue(player.invAdd(player.inv, SWORD.asRSCM(), 1, vars).failure)
        assertEquals(before, player.inv.objs.toList())
    }

    @Test
    fun `stackable ground items with vars never merge with plain ones`() {
        val registry = ObjRegistry(ZoneUpdateMap())
        val marked = InvObj(COINS, 5, legacyObjVars(1))
        registry.add(Obj.fromOwner(player, TILE, marked))
        registry.add(Obj.fromOwner(player, TILE, COINS, 3))
        registry.add(Obj.fromOwner(player, TILE, COINS, 4))
        val ground = registry.findAll(TILE).toList()
        assertEquals(setOf(5 to marked.vars, 7 to ObjVars.EMPTY), ground.map { it.count to it.vars }.toSet())
    }

    @Test
    fun `the client is told about changed slots only`() {
        val transmitter = AffixTransmitter(storage)
        transmitter.onInvUpdated(player, player.inv)
        assertTrue(payloads().isEmpty())
        player.inv[2] = affixedSword()
        player.inv[5] = affixedSword()
        transmitter.onInvUpdated(player, player.inv)
        val swordId = SWORD.asRSCM()
        val name = "Oxhide ${type(SWORD).name} of Devotion"
        val details = "$swordId|2|50|$name|+2 melee strength|+1 prayer bonus"
        val invId = player.inv.type.id
        assertEquals(listOf("1|$invId|1~2|$details~5|$details"), payloads())
        transmitter.onInvUpdated(player, player.inv)
        player.inv[2] = InvObj(SWORD)
        transmitter.onInvUpdated(player, player.inv)
        assertEquals("1|$invId|0~2|-1", payloads().last())
        assertEquals(2, payloads().size)
        transmitter.forget(player)
        transmitter.onInvUpdated(player, player.inv)
        assertEquals("1|$invId|1~5|$details", payloads().last())
    }

    @Test
    fun `large updates split without losing entries and reset once`() {
        val item = AffixEntry.Item(1, 2, 100, "name|~", List(6) { "a line of affix text" })
        val entries = List(800) { AffixEntry(it, item) }
        val payloads = AffixPayload.encode(95, reset = true, entries)
        assertTrue(payloads.size > 1)
        assertTrue(payloads.all { it.length <= AffixPayload.MAX_LENGTH })
        assertEquals(1, payloads.count { it.startsWith("1|95|1~") })
        val slots = payloads.flatMap { it.split("~").drop(1) }.map { it.substringBefore("|").toInt() }
        assertEquals(List(800) { it }, slots)
        assertFalse(payloads.first().contains("name|~"))
    }

    @Test
    fun `stackable and unequippable items cannot hold affixes`() {
        assertEquals(AffixSlot.Weapon, AffixCatalog.slotOf(type(SWORD)))
        assertEquals(AffixSlot.Jewellery, AffixCatalog.slotOf(type("obj.amulet_of_strength")))
        assertNull(AffixCatalog.slotOf(type(COINS)))
        assertNull(AffixCatalog.slotOf(type("obj.bronze_dart")))
    }

    private fun rare(): ItemAffixes {
        val oxhide = catalog.affixes.first { it.name == "Oxhide" }
        val devotion = catalog.affixes.first { it.name == "of Devotion" }
        val rolls =
            listOf(RolledAffix(oxhide, RolledAffix.MAX_ROLL), RolledAffix(devotion, 0))
        return ItemAffixes(AffixRarity.Rare, 50, rolls)
    }

    private fun affixedSword(): InvObj = InvObj(SWORD, 1, storage.write(ObjVars.EMPTY, rare()))

    private fun payloads(): List<String> =
        client.filterIsInstance<RunClientScript>().map { it.values.single() as String }

    private fun type(name: String): ItemServerType =
        checkNotNull(ServerCacheManager.getItem(name.asRSCM()))

    private fun inventory(name: String, size: Int): Inventory =
        Inventory(checkNotNull(ServerCacheManager.getInventory(name.asRSCM())), arrayOfNulls(size))

    companion object {
        private const val SWORD = "obj.bronze_sword"
        private const val COINS = "obj.coins"
        private val TILE = CoordGrid(3200, 3200, 0)
        private val restored = mutableListOf<() -> Unit>()

        @JvmStatic
        @BeforeAll
        @OptIn(InternalApi::class)
        fun cache() {
            val revision =
                Files.readAllLines(Path.of("game.yml"))
                    .first { it.startsWith("revision:") }
                    .substringAfter(":")
                    .trim()
                    .substringBefore(".")
                    .toInt()
            ServerCacheManager.init(revision).close()
            val fields =
                listOf(
                    "org.rsmod.api.invtx.InvTransactionsScriptKt" to "cachedInventoryTransactions",
                    "org.rsmod.api.invtx.VirtualInvTransactionsKt" to "cachedPlayerItemStorage",
                )
            for ((owner, name) in fields) {
                val field =
                    Class.forName(owner).getDeclaredField(name).apply { isAccessible = true }
                val old = field.get(null)
                restored += { field.set(null, old) }
            }
            val oldStorage = InvVirtualStorageHolder.instance
            restored += { InvVirtualStorageHolder.instance = oldStorage }
            with(InvTransactionsScript(PlayerItemStorage(emptySet()))) {
                ScriptContext(EventBus(), CheatCommandMap(), EngineQueueCache()).startup()
            }
        }

        @JvmStatic
        @AfterAll
        fun restore() {
            restored.asReversed().forEach { it() }
            restored.clear()
        }
    }
}
