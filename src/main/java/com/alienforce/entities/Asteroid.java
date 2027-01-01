package com.alienforce.entities;

import com.alienforce.assets.AssetManager;
import com.alienforce.assets.ImageKey;
import com.alienforce.entities.amo.Bullet;
import com.alienforce.motion.Position;
import com.alienforce.motion.Velocity;
import com.alienforce.utils.Constants;

import java.awt.Image;
import java.util.List;
import java.util.Optional;
import java.util.Random;
import java.util.stream.Stream;
import lombok.Getter;

import static com.alienforce.assets.AssetManager.getImage;

/// Represents a rotating, damageable asteroid that despawns outside the playfield.
public class Asteroid extends GameObject {

    private static final double PI2 = Math.PI * 2;

    private static final Random random = new Random();
    private static final List<Image> sprites = Stream.of(
            ImageKey.ASTEROID_1, ImageKey.ASTEROID_2, ImageKey.ASTEROID_3,
            ImageKey.ASTEROID_4
        )
        .map(AssetManager::getImage)
        .filter(Optional::isPresent)
        .map(Optional::get)
        .toList();

    private final Image sprite;
    /// Legacy bullet-kill flag; this class does not currently set it.
    private boolean killedByBullet;
    private final int spriteIndex;
    @Getter
    private final double angularVelocity;

    // CONSTRUCTOR:
    /// Creates an asteroid with a random sprite, size, health, and rotation speed.
    ///
    /// @param position the world position
    /// @param velocity the movement vector
    public Asteroid(final Position position, final Velocity velocity) {
        spriteIndex = random.nextInt(sprites.size());
        sprite = sprites.get(spriteIndex);
        setPosition(position);
        setVelocity(velocity);
        setRotationAngle(Math.random() * PI2);

        final double ss = .75 * Math.random() + .75;
        setRadius(30* ss);
        setHealth(1 + spriteIndex);
        setScale(0.3 * ss);

        if (Math.random() < .5) {
            angularVelocity =  Math.random() / 20;
        } else {
            angularVelocity = - Math.random() / 20;
        }
    }

    /// Returns the image used to draw this object, or `null` if no sprite is available.
    ///
    /// @return the image used to draw this object, or `null` if no sprite is available
    @Override
    public Image getSprite() {
        return sprite;
    }

    /// Advances this object by one update tick.
    @Override
    public void update() {
        // update position according to velocity:
        setRotationAngle(getNextAngle());
        setPosition(getPosition().add(getVelocity()));

        // remove asteroid if it goes too far off-screen (with buffer for spawning)
        // only setAlive(false) so we don't award score for flying off - score is only for shot asteroids
        final double buffer = 100;

        if (getPosition() instanceof Position(final var x, final var y)) {
            if (x < -buffer || x > Constants.WIDTH + buffer
                    || y < -buffer || y > Constants.HEIGHT + buffer) {
                die();
            }
        }
    }

    /// Advances the rotation angle and wraps it around a full turn.
    ///
    /// @return advances the rotation angle and wraps it around a full turn
    private double getNextAngle() {
        final double nextAngle = getRotationAngle() + angularVelocity;
        if (nextAngle > PI2) {
            return nextAngle - PI2;
        }
        return nextAngle;
    }

    /// Handles a collision with another object.
    ///
    /// @param collidable the other object in the collision
    @Override
    public void collide(final Collidable collidable) {
        switch (collidable) {
            case Asteroid _ -> die();
            case Bullet _, Player _, Alien _ -> setHealth(getHealth() - 1);
            case null, default -> {
            }
        }
    }

    /// Returns the legacy bullet-kill flag, which remains false in the current implementation.
    ///
    /// @return the legacy bullet-kill flag
    public boolean wasKilledByBullet() {
        return killedByBullet;
    }
}
