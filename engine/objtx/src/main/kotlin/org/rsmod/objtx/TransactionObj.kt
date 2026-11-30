package org.rsmod.objtx

import org.rsmod.objvars.ObjVars

public data class TransactionObj(
    public val id: Int,
    public val count: Int = 1,
    public val vars: ObjVars = ObjVars.EMPTY,
) {
    public val hasVars: Boolean
        get() = vars.isNotEmpty()
}
