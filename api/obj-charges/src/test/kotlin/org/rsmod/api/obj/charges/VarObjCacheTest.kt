package org.rsmod.api.obj.charges

import dev.openrune.ServerCacheManager
import dev.openrune.rscm.RSCM.asRSCM
import dev.openrune.rscm.RSCMType
import dev.openrune.types.varp.VarpLifetime
import java.nio.file.Files
import java.nio.file.Path
import org.junit.jupiter.api.Assertions.assertEquals
import org.junit.jupiter.api.BeforeAll
import org.junit.jupiter.api.Test
import org.junit.jupiter.api.parallel.Execution
import org.junit.jupiter.api.parallel.ExecutionMode
import org.junit.jupiter.api.parallel.ResourceLock
import org.rsmod.game.vars.get
import org.rsmod.game.vars.legacy
import org.rsmod.game.vars.legacyObjVars

/** The packed cache holds base varobjs, and every varobjbit points at one. */
@Execution(ExecutionMode.SAME_THREAD)
@ResourceLock("ServerCacheManager")
class VarObjCacheTest {
    @Test
    fun `legacy base varobj is packed and saved with the item`() {
        val legacy = checkNotNull(ServerCacheManager.getVarObj(LEGACY.asRSCM(RSCMType.VAROBJ)))
        assertEquals(VarpLifetime.Perm, legacy.scope)
    }

    @Test
    fun `every existing varobjbit lives in the legacy varobj with its bit range intact`() {
        val legacy = LEGACY.asRSCM(RSCMType.VAROBJ)
        for ((name, bits) in BITS) {
            val type = checkNotNull(ServerCacheManager.getVarObjBit(name.asRSCM(RSCMType.VAROBJBIT))) { name }
            assertEquals(legacy, type.varobj, name)
            assertEquals(legacy, type.baseVar.id, name)
            assertEquals(bits, type.bits, name)
        }
    }

    @Test
    fun `a saved legacy value loads into its bit ranges and saves back unchanged`() {
        for (saved in listOf(0, 1, 16383, Int.MAX_VALUE, Int.MIN_VALUE, -1)) {
            val vars = legacyObjVars(saved)
            assertEquals(saved, vars.legacy)
            assertEquals(saved and 0x3FFF, vars["varobjbit.charges_16383"])
            assertEquals(saved ushr 18, vars["varobjbit.snakeboss_blowpipe_flakes"])
        }
    }

    private companion object {
        const val LEGACY = "varobj.legacy"

        val BITS =
            mapOf(
                "varobjbit.charges_16383" to 0..13,
                "varobjbit.tumeken_charges" to 0..14,
                "varobjbit.stamina_charges" to 0..10,
                "varobjbit.snakeboss_blowpipe_darttype" to 0..3,
                "varobjbit.snakeboss_blowpipe_dartcount" to 4..17,
                "varobjbit.snakeboss_blowpipe_flakes" to 18..31,
                "varobjbit.venator_bow_charges" to 0..15,
                "varobjbit.bottomless_milk_type" to 14..15,
                "varobjbit.charges_65535" to 0..15,
                "varobjbit.ayak_rune_charges" to 16..16,
                "varobjbit.crondis_water" to 0..6,
                "varobjbit.bank_filler" to 0..0,
            )

        @JvmStatic
        @BeforeAll
        fun cache() {
            val root =
                generateSequence(Path.of("").toAbsolutePath()) { it.parent }
                    .first { Files.isRegularFile(it.resolve("game.yml")) }
            val revision =
                Files.readAllLines(root.resolve("game.yml"))
                    .first { it.startsWith("revision:") }
                    .substringAfter(':')
                    .trim()
                    .substringBefore('.')
                    .toInt()
            ServerCacheManager.init(revision).close()
        }
    }
}
