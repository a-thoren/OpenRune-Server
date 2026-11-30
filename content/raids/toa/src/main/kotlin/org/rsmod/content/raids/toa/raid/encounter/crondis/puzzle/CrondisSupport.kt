package org.rsmod.content.raids.toa.raid.encounter.crondis.puzzle

import dev.openrune.rscm.RSCM.asRSCM
import dev.openrune.rscm.RSCMType
import org.rsmod.game.entity.Player
import org.rsmod.game.inv.InvObj
import org.rsmod.game.vars.get
import org.rsmod.game.vars.with

internal const val CONTAINER_FULL = 100

private const val WATER_VAROBJ = "varobjbit.crondis_water"

private val CONTAINER_ID: Int by lazy { CrondisObjs.CONTAINER.asRSCM(RSCMType.OBJ) }

internal val InvObj.containerWater: Int
    get() = vars[WATER_VAROBJ]

internal fun Player.containerSlot(): Int? = inv.indices.firstOrNull { inv[it]?.id == CONTAINER_ID }

internal fun Player.containerWater(): Int {
    val slot = containerSlot() ?: return 0
    return inv[slot]?.containerWater ?: 0
}

internal fun Player.setContainerWater(slot: Int, water: Int) {
    val obj = inv[slot] ?: return
    inv[slot] = InvObj(CrondisObjs.CONTAINER, obj.count, obj.vars.with(WATER_VAROBJ, water))
}

internal fun Player.removeContainers() {
    for (slot in inv.indices) {
        if (inv[slot]?.id == CONTAINER_ID) inv[slot] = null
    }
}
