@file:OptIn(UncheckedVarObj::class)

package org.rsmod.game.vars

import dev.openrune.ServerCacheManager
import dev.openrune.rscm.RSCM.asRSCM
import dev.openrune.rscm.RSCMType
import dev.openrune.types.VarObjBitType
import dev.openrune.types.VarObjType
import org.rsmod.objvars.ObjVars
import org.rsmod.objvars.UncheckedVarObj
import org.rsmod.utils.bits.bitMask
import org.rsmod.utils.bits.getBits
import org.rsmod.utils.bits.withBits

public const val LEGACY_VAROBJ: String = "varobj.legacy"

/** The single 32-bit value that `inventory_objs.vars` stores for an obj. */
public val ObjVars.legacy: Int
    get() = if (isEmpty()) 0 else get(LEGACY_VAROBJ.asRSCM(RSCMType.VAROBJ))

public fun legacyObjVars(value: Int): ObjVars =
    if (value == 0) {
        ObjVars.EMPTY
    } else {
        ObjVars.EMPTY.with(LEGACY_VAROBJ.asRSCM(RSCMType.VAROBJ), value)
    }

public operator fun ObjVars.get(varobj: VarObjType): Int = get(varobj.id)

public fun ObjVars.with(varobj: VarObjType, value: Int): ObjVars = with(varobj.id, value)

public fun ObjVars.without(varobj: VarObjType): ObjVars = without(varobj.id)

public operator fun ObjVars.get(varobjbit: VarObjBitType): Int =
    get(varobjbit.varobj).getBits(varobjbit.bits)

public fun ObjVars.with(varobjbit: VarObjBitType, value: Int): ObjVars {
    assertVarObjBitBounds(varobjbit, value)
    val packed = get(varobjbit.varobj).withBits(varobjbit.bits, value)
    return with(varobjbit.varobj, packed)
}

public fun ObjVars.without(varobjbit: VarObjBitType): ObjVars = with(varobjbit, 0)

public operator fun ObjVars.get(varobjbit: String): Int = get(varObjBitType(varobjbit))

public fun ObjVars.with(varobjbit: String, value: Int): ObjVars =
    with(varObjBitType(varobjbit), value)

public fun ObjVars.without(varobjbit: String): ObjVars = without(varObjBitType(varobjbit))

private fun varObjBitType(varobjbit: String): VarObjBitType =
    ServerCacheManager.getVarObjBit(varobjbit.asRSCM(RSCMType.VAROBJBIT))
        ?: error("Unable to find varobjbit: $varobjbit")

private fun assertVarObjBitBounds(varobjbit: VarObjBitType, value: Int) {
    val maxValue = varobjbit.bits.bitMask
    require(value in 0..maxValue) {
        "Varobjbit overflow on varobjbit ${varobjbit.id} " +
            "Value $value is outside the range 0-$maxValue (type=$varobjbit)"
    }
}
