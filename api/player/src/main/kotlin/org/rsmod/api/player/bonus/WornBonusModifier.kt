package org.rsmod.api.player.bonus

import org.rsmod.game.entity.Player

/** Adjusts the bonuses a player gets from worn objs, after their types' own bonuses are summed. */
public fun interface WornBonusModifier {
    public fun modify(player: Player, bonuses: WornBonuses.Bonuses): WornBonuses.Bonuses
}
