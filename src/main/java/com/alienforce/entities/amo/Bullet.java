package com.alienforce.entities.amo;

import com.alienforce.entities.Alien;
import com.alienforce.entities.Asteroid;
import com.alienforce.entities.BossAlien;
import com.alienforce.entities.Collidable;
import com.alienforce.entities.Player;
import com.alienforce.entities.SelfDefendable;
import com.alienforce.entities.Updatable;
import com.alienforce.motion.Position;
import com.alienforce.motion.Velocity;
import com.alienforce.utils.Constants;

/// Defines shared bullet movement and collision behavior.
public interface Bullet extends Updatable, Collidable {
    /// Returns the current world position.
    ///
    /// @return the current world position
    Position getPosition();

    /// Updates the world position.
    ///
    /// @param position the world position
    void setPosition(final Position position);

    /// Returns the movement vector per update.
    ///
    /// @return the movement vector per update
    Velocity getVelocity();

    /// Marks the object as dead by setting its health to zero.
    void die();

    /// Returns the entity that fired this bullet.
    ///
    /// @return the entity that fired this bullet
    SelfDefendable getOwner();

    /// Advances this object by one update tick.
    @Override
    default void update() {
        // update position according to velocity:
        setPosition(getPosition().add(getVelocity()));

        if (getPosition() instanceof Position(var x, var y)) {
            if (x < 0 || x > Constants.WIDTH
                    || y < 0 || y > Constants.HEIGHT) {
                die();
            }
        }
    }

    /// Handles a collision with another object.
    ///
    /// @param collidable the other object in the collision
    @Override
    default void collide(final Collidable collidable) {
        switch (collidable) {
            case SelfDefendable selfDefendable when (getOwner() == selfDefendable) -> {

            }
            case BossAlien _ when (getOwner() instanceof Player player) -> {
                player.incrementScore(7);
                die();
            }
            case Alien _ when (getOwner() instanceof Player player) -> {
                player.incrementScore(5);
                die();
            }
            case Asteroid _ when (getOwner() instanceof Player player) -> {
                player.incrementScore(2);
                die();
            }

            case Bullet otherBullet when (getOwner() == otherBullet.getOwner()) -> {
            }

            case null -> {

            }
            default -> die();
        }
    }
}
