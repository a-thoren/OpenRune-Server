package org.rsmod.objvars

@Retention(AnnotationRetention.BINARY)
@Target(AnnotationTarget.FUNCTION)
@RequiresOptIn(
    level = RequiresOptIn.Level.ERROR,
    message = "Raw varobj ids bypass type-safety. Prefer the VarObjType and VarObjBitType accessors.",
)
public annotation class UncheckedVarObj
