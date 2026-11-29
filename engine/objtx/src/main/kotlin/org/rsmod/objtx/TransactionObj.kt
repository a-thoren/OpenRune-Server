package org.rsmod.objtx

public data class TransactionObj(
    public val id: Int,
    public val count: Int = 1,
    public val vars: Int = 0,
) {
    /**
     * Any non-zero value counts, including one with only bit 31 set (`vars < 0`), so a varobjbit
     * that spans the sign bit is never mistaken for "no vars".
     */
    public val hasVars: Boolean
        get() = vars != 0
}
