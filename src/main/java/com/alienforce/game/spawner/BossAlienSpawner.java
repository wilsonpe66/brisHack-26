package com.alienforce.game.spawner;

import com.alienforce.entities.Alien;
import com.alienforce.entities.BossAlien;
import com.alienforce.entities.Player;
import com.alienforce.game.WorldState;
import com.alienforce.motion.Position;
import com.alienforce.motion.Velocity;
import com.alienforce.utils.GameLevel;

/// Spawns boss aliens using the current level settings.
public class BossAlienSpawner extends AlienSpawner {

    /// Creates a `BossAlienSpawner` with the supplied configuration.
    ///
    /// @param worldState the world containing the entity
    public BossAlienSpawner(WorldState worldState) {
        super(worldState);
    }

    /// Creates an entity at the supplied position, aimed toward the player.
    ///
    /// @param position the world position
    /// @param player the player associated with this operation
    /// @return the new entity moving toward the player
    @Override
    protected Alien fromPosition(final Position position, final Player player) {
        final double angle = player.getPosition().minus(position).getRotation();
        final GameLevel gameLevel = worldState.gameLevel();
        final double alienSpeed = gameLevel.bossAlien().speed();
        return new BossAlien(gameLevel, position, Velocity.fromAngleAndSpeed(angle, alienSpeed), player);
    }
}
