@file:OptIn(UncheckedVarObj::class)

package org.rsmod.game.vars

import dev.openrune.types.VarObjBitType
import dev.openrune.types.VarObjType
import org.rsmod.objvars.ObjVars
import org.rsmod.objvars.UncheckedVarObj
import org.rsmod.utils.bits.bitMask
import org.rsmod.utils.bits.getBits
import org.rsmod.utils.bits.withBits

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

private fun assertVarObjBitBounds(varobjbit: VarObjBitType, value: Int) {
    val maxValue = varobjbit.bits.bitMask
    require(value in 0..maxValue) {
        "Varobjbit overflow on varobjbit ${varobjbit.id} " +
            "Value $value is outside the range 0-$maxValue (type=$varobjbit)"
    }
}
