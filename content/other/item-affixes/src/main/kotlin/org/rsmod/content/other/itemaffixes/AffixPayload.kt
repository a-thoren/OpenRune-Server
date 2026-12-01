package org.rsmod.content.other.itemaffixes

/** What the client shows for one slot. A null [item] means the slot has no affixes any more. */
data class AffixEntry(val slot: Int, val item: Item?) {
    data class Item(
        val obj: Int,
        val rarity: Int,
        val itemLevel: Int,
        val name: String,
        val lines: List<String>,
    )
}

/**
 * Encodes slot changes of one inventory as `version|inv|reset~entry~entry...`. An entry is
 * `slot|obj|rarity|itemLevel|name|line|line...`, or `slot|-1` to clear the slot. `reset` is 1 when
 * the client must forget the inventory first. Updates that do not fit one payload are split; only
 * the first one resets.
 */
object AffixPayload {
    const val VERSION = 1
    const val MAX_LENGTH = 20_000
    private const val FIELD = "|"
    private const val ENTRY = "~"

    fun encode(inv: Int, reset: Boolean, entries: List<AffixEntry>): List<String> {
        val payloads = mutableListOf<String>()
        var current = StringBuilder(header(inv, reset))
        for (entry in entries) {
            val encoded = encode(entry)
            if (current.length + ENTRY.length + encoded.length > MAX_LENGTH) {
                payloads += current.toString()
                current = StringBuilder(header(inv, reset = false))
            }
            current.append(ENTRY).append(encoded)
        }
        payloads += current.toString()
        return payloads
    }

    private fun header(inv: Int, reset: Boolean): String =
        listOf(VERSION, inv, if (reset) 1 else 0).joinToString(FIELD)

    private fun encode(entry: AffixEntry): String {
        val item = entry.item ?: return "${entry.slot}$FIELD-1"
        val fields = listOf(entry.slot, item.obj, item.rarity, item.itemLevel, clean(item.name))
        return (fields + item.lines.map(::clean)).joinToString(FIELD)
    }

    private fun clean(text: String): String = text.replace(FIELD, " ").replace(ENTRY, " ")
}
