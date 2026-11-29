package dev.openrune.types

import dev.openrune.ServerCacheManager
import dev.openrune.definition.Definition
import dev.openrune.toml.rsconfig.RsTableHeaders

/** A bit range ([startBit]..[endBit]) inside the base [varobj], like a varbit inside a varp. */
@RsTableHeaders("varobjbit")
data class VarObjBitType(
    override var id: Int = -1,
    var varobj: Int = -1,
    var startBit: Int = -1,
    var endBit: Int = -1,
) : Definition {

    val baseVar: VarObjType
        get() = ServerCacheManager.getVarObj(varobj) ?: error("Unable to find varobj: $varobj")

    val bits: IntRange
        get() = startBit..endBit
}
