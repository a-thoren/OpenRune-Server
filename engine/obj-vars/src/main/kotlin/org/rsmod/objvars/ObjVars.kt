package org.rsmod.objvars

/**
 * An immutable sparse map of varobj id to 32-bit value, held by a single obj instance.
 *
 * Entries are `(id, value)` pairs sorted by id, and a value of 0 is never stored. Every set of vars
 * therefore has exactly one representation, which makes content equality reliable for deciding
 * whether two objs may share a stack.
 */
public class ObjVars private constructor(private val entries: IntArray) {
    public val size: Int
        get() = entries.size / ENTRY_SIZE

    public fun isEmpty(): Boolean = entries.isEmpty()

    public fun isNotEmpty(): Boolean = entries.isNotEmpty()

    @UncheckedVarObj
    public operator fun get(id: Int): Int {
        val index = indexOf(id)
        return if (index < 0) 0 else entries[index + 1]
    }

    @UncheckedVarObj
    public fun with(id: Int, value: Int): ObjVars {
        require(id >= 0) { "Invalid varobj id: $id" }
        val index = indexOf(id)
        return when {
            value == 0 -> if (index < 0) this else removeAt(index)
            index < 0 -> insertAt(index.inv(), id, value)
            entries[index + 1] == value -> this
            else -> ObjVars(entries.copyOf().also { it[index + 1] = value })
        }
    }

    @UncheckedVarObj
    public fun without(id: Int): ObjVars {
        val index = indexOf(id)
        return if (index < 0) this else removeAt(index)
    }

    @UncheckedVarObj
    public fun forEach(action: (id: Int, value: Int) -> Unit) {
        for (index in entries.indices step ENTRY_SIZE) {
            action(entries[index], entries[index + 1])
        }
    }

    override fun equals(other: Any?): Boolean =
        this === other || (other is ObjVars && entries.contentEquals(other.entries))

    override fun hashCode(): Int = entries.contentHashCode()

    override fun toString(): String {
        val pairs = entries.indices.step(ENTRY_SIZE).map { "${entries[it]}=${entries[it + 1]}" }
        return "ObjVars(${pairs.joinToString()})"
    }

    /** Returns the index of [id], or the inverted index at which it would be inserted. */
    private fun indexOf(id: Int): Int {
        for (index in entries.indices step ENTRY_SIZE) {
            if (entries[index] == id) {
                return index
            }
            if (entries[index] > id) {
                return index.inv()
            }
        }
        return entries.size.inv()
    }

    private fun insertAt(index: Int, id: Int, value: Int): ObjVars {
        val copy = IntArray(entries.size + ENTRY_SIZE)
        entries.copyInto(copy, destinationOffset = 0, startIndex = 0, endIndex = index)
        copy[index] = id
        copy[index + 1] = value
        entries.copyInto(copy, destinationOffset = index + ENTRY_SIZE, startIndex = index)
        return ObjVars(copy)
    }

    private fun removeAt(index: Int): ObjVars {
        if (entries.size == ENTRY_SIZE) {
            return EMPTY
        }
        val copy = IntArray(entries.size - ENTRY_SIZE)
        entries.copyInto(copy, destinationOffset = 0, startIndex = 0, endIndex = index)
        entries.copyInto(copy, destinationOffset = index, startIndex = index + ENTRY_SIZE)
        return ObjVars(copy)
    }

    public companion object {
        private const val ENTRY_SIZE = 2

        @JvmField public val EMPTY: ObjVars = ObjVars(IntArray(0))
    }
}
