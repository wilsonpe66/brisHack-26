package com.alienforce.entities;

import com.alienforce.assets.AssetManager;
import com.alienforce.assets.ImageKey;
import com.alienforce.motion.Position;
import com.alienforce.motion.Velocity;
import com.alienforce.utils.PiConstants;
import java.awt.Color;
import java.awt.Image;
import java.security.SecureRandom;
import java.util.List;
import java.util.Optional;
import java.util.Random;
import java.util.stream.Stream;
import lombok.Getter;


/// Represents an animated background planet.
public class Planet extends GameObject {

    private static final Random random = new SecureRandom();

    private final static List<Image> sprites = Stream.of(
            ImageKey.PLANET_1, ImageKey.PLANET_2, ImageKey.PLANET_3,
            ImageKey.PLANET_4, ImageKey.PLANET_5, ImageKey.PLANET_6,
            ImageKey.PLANET_7, ImageKey.PLANET_8
        )
        .map(AssetManager::getImage)
        .filter(Optional::isPresent)
        .map(Optional::get)
        .toList();

    @Getter
    final Color color;
    private final Image sprite;
    double theta = 0;

    /// Creates a `Planet` with the supplied configuration.
    ///
    /// @param position the world position
    /// @param velocity the movement vector
    /// @param color the color
    public Planet(final Position position, final Velocity velocity, final Color color) {
        this.color = color;
        setPosition(position);
        setVelocity(velocity);
        setRotationAngle(Math.random() * PiConstants.TAU);
        setRadius(100 + 200 * Math.random());
        setHealth(1);
        setScale(1 - .75 * Math.random());

        final int size = sprites.size();

        sprite = sprites.get(random.nextInt(size));
    }

    /// Returns the current object radius.
    ///
    /// @return the current object radius
    @Override
    public final double getRadius() {
        return super.getRadius() * (.75 + Math.abs(Math.sin(theta)) + .25);
    }

    /// Returns the image used to draw this object, or `null` if no sprite is available.
    ///
    /// @return the image used to draw this object, or `null` if no sprite is available
    @Override
    public Image getSprite() {
        return sprite;
    }

    /// Handles a collision with another object.
    ///
    /// @param collidable the other object in the collision
    @Override
    public void collide(final Collidable collidable) {
    }

    /// Advances this object by one update tick.
    @Override
    public void update() {
        theta += .001;
        if (theta > PiConstants.TAU) {
            theta -= PiConstants.TAU;
        }
    }
}
