package dev.openrune.codec.osrs.impl

import dev.openrune.definition.opcode.DefinitionOpcode
import dev.openrune.definition.opcode.OpcodeDefinitionCodec
import dev.openrune.definition.opcode.OpcodeList
import dev.openrune.definition.opcode.OpcodeType.BOOLEAN.enumType
import dev.openrune.types.VarObjType
import dev.openrune.types.varp.VarpLifetime

class VarObjTypeCodec(val custom: Map<Int, VarObjType>? = emptyMap()) :
    OpcodeDefinitionCodec<VarObjType>() {

    override val definitionCodec =
        OpcodeList<VarObjType>().apply {
            add(DefinitionOpcode(1, enumType<VarpLifetime>(), VarObjType::scope))
        }

    override fun VarObjType.createData() {
        if (custom == null) return

        val type = custom[id] ?: return

        scope = type.scope
    }

    override fun createDefinition(): VarObjType = VarObjType()
}
