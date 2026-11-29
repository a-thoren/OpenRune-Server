package dev.openrune.types

import dev.openrune.definition.Definition
import dev.openrune.toml.rsconfig.RsTableHeaders
import dev.openrune.types.varp.VarpLifetime

/**
 * A base obj var: one 32-bit value stored on an item, the way a [VarpServerType] is stored on a
 * player. [VarObjBitType]s are bit ranges inside one of these.
 *
 * [scope] mirrors varps: [VarpLifetime.Perm] values are saved with the item, [VarpLifetime.Temp]
 * values are dropped when the item is saved.
 */
@RsTableHeaders("varobj")
data class VarObjType(
    override var id: Int = -1,
    var scope: VarpLifetime = VarpLifetime.Perm,
) : Definition
