package com.alienforce.game.spawner;

import com.alienforce.entities.GameObject;
import com.alienforce.entities.Player;

/// Creates a game entity relative to a player.
///
/// @param <SpawnType> the type of value or entity produced
@FunctionalInterface
public interface Spawner<SpawnType extends GameObject> {

    /// Creates an entity relative to the supplied player.
    ///
    /// @param player the player used to aim the spawned entity
    /// @return the newly created entity
    SpawnType spawn(final Player player);
}
