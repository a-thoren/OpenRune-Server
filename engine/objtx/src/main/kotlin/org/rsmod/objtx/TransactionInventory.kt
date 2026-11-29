package org.rsmod.objtx

import java.util.BitSet
import kotlin.math.min

public class TransactionInventory<T>(
    public val stackType: StackType,
    public val output: Array<T?>,
    public val image: Array<TransactionObj?>,
    public val placeholders: Boolean = false,
    public val modifiedSlots: BitSet? = null,
) {
    internal val stackAll: Boolean
        get() = stackType == AlwaysStack

    internal val stackNone: Boolean
        get() = stackType == NeverStack

    internal fun freeSpace(): Int = image.count { it == null }

    internal fun occupiedSpace(): Int = image.count { it != null }

    internal fun indexOfNull(startIndex: Int, capacity: Int = image.size): Int? {
        for (i in image.indices) {
            val slot = (i + startIndex) % capacity
            if (image[slot] == null) {
                return slot
            }
        }
        return null
    }

    /**
     * Slots holding [obj] in the order an id-only delete should consume them: [preferredSlot] first
     * when it holds [obj], then copies without vars, then copies with vars. Scanning wraps around
     * from [preferredSlot] (or slot 0). Asking for an id should never take an item that carries
     * vars while a plain copy is available.
     */
    internal fun deletionOrderOf(
        obj: Int,
        max: Int,
        preferredSlot: Int? = null,
    ): List<Int> {
        val slots = ArrayList<Int>(min(max, image.size).coerceAtLeast(0))
        if (max <= 0) {
            return slots
        }
        if (preferredSlot != null && image[preferredSlot]?.id == obj) {
            slots += preferredSlot
        }
        val startIndex = preferredSlot ?: 0
        for (plainPass in booleanArrayOf(true, false)) {
            for (i in image.indices) {
                if (slots.size >= max) {
                    return slots
                }
                val slot = (i + startIndex) % image.size
                if (slot == preferredSlot) {
                    continue
                }
                val candidate = image[slot] ?: continue
                if (candidate.id == obj && candidate.hasVars != plainPass) {
                    slots += slot
                }
            }
        }
        return slots
    }

    /** Slot that an id-only delete should take from first. See [deletionOrderOf]. */
    internal fun deletionSlotOf(obj: Int, preferredSlot: Int? = null): Int? {
        if (preferredSlot != null && image[preferredSlot]?.id == obj) {
            return preferredSlot
        }
        val startIndex = preferredSlot ?: 0
        return indexOfPlain(obj, startIndex) ?: indexOfVarObj(obj, startIndex)
    }

    /** Slots holding [obj] with vars, scanning from [startIndex] and wrapping around. */
    internal fun indexesOfVarObj(
        obj: Int,
        max: Int,
        startIndex: Int = 0,
    ): List<Int> {
        val slots = ArrayList<Int>(min(max, image.size).coerceAtLeast(0))
        for (i in image.indices) {
            val slot = (i + startIndex) % image.size
            val candidate = image[slot] ?: continue
            if (candidate.id == obj && candidate.hasVars) {
                slots += slot
                if (slots.size >= max) {
                    break
                }
            }
        }
        return slots
    }

    /**
     * First slot holding [obj] **without vars**, scanning from [startIndex] and wrapping around. A
     * copy with vars is never a stacking target: merging into it would either drop its vars or hand
     * them to items that never had them.
     */
    internal fun indexOfPlain(obj: Int, startIndex: Int = 0): Int? {
        for (i in image.indices) {
            val slot = (i + startIndex) % image.size
            val candidate = image[slot] ?: continue
            if (candidate.id == obj && !candidate.hasVars) {
                return slot
            }
        }
        return null
    }

    private fun indexOfVarObj(obj: Int, startIndex: Int): Int? {
        for (i in image.indices) {
            val slot = (i + startIndex) % image.size
            val candidate = image[slot] ?: continue
            if (candidate.id == obj && candidate.hasVars) {
                return slot
            }
        }
        return null
    }

    internal fun countPlain(obj: Int): Int = image.count { it != null && it.id == obj && !it.hasVars }

    internal fun countVarObj(obj: Int): Int = image.count { it != null && it.id == obj && it.hasVars }

    internal operator fun set(slot: Int, obj: TransactionObj?) {
        image[slot] = obj
        modifiedSlots?.set(slot)
    }

    internal operator fun get(slot: Int): TransactionObj? = image[slot]

    override fun toString(): String =
        "TransactionInventory(stackType=$stackType, invSize=${image.size})"

    public sealed class StackType

    public data object NormalStack : StackType()

    public data object AlwaysStack : StackType()

    public data object NeverStack : StackType()
}
