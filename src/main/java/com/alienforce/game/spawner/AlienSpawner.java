package com.alienforce.game.spawner;

import com.alienforce.entities.Alien;
import com.alienforce.entities.Player;
import com.alienforce.game.WorldState;
import com.alienforce.motion.Position;
import com.alienforce.motion.Velocity;
import com.alienforce.utils.Constants;
import java.util.List;
import java.util.Random;

/// Spawns aliens outside a randomly chosen screen edge.
public class AlienSpawner implements Spawner<Alien> {

    private static final Random random = new Random();
    protected final WorldState worldState;
    /// Spawn functions for the four screen edges, aimed at the player's current position.
    private final List<Spawner<Alien>> SIDES = List.of(
        player -> fromPosition(new Position(random.nextDouble() * Constants.WIDTH, -Constants.ASTEROID_OFFSET), player), // top
        player -> fromPosition(new Position(random.nextDouble() * Constants.WIDTH, Constants.HEIGHT + Constants.ASTEROID_OFFSET), player), // bottom
        player -> fromPosition(new Position(-Constants.ASTEROID_OFFSET, random.nextDouble() * Constants.HEIGHT), player), // left
        player -> fromPosition(new Position(Constants.WIDTH + Constants.ASTEROID_OFFSET, random.nextDouble() * Constants.HEIGHT), player)  // right
    );

    /// Creates an alien spawner for the supplied world.
    ///
    /// @param worldState the world containing the entity
    public AlienSpawner(WorldState worldState) {
        this.worldState = worldState;
    }

    /// Creates an entity at the supplied position, aimed toward the player.
    ///
    /// @param position the world position
    /// @param player the player the alien will pursue
    /// @return the new entity moving toward the player
    protected Alien fromPosition(final Position position, final Player player) {
        final double angle = player.getPosition().minus(position).getRotation();
        final double alienSpeed = worldState.gameLevel().alien().speed();
        return new Alien(worldState.gameLevel(), position, Velocity.fromAngleAndSpeed(angle, alienSpeed), player);
    }

    /// Spawns an alien at a randomly selected screen edge.
    ///
    /// @param player the player the alien will pursue
    /// @return the newly created entity
    @Override
    public Alien spawn(final Player player) {
        return SIDES.get(random.nextInt(SIDES.size())).spawn(player);
    }

}
