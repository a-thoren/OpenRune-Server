package org.rsmod.objtx

import org.rsmod.objvars.ObjVars

data class Obj(val id: Int, val count: Int = 1, var vars: ObjVars = ObjVars.EMPTY)
