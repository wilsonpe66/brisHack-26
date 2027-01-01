package com.alienforce.entities.amo;

import com.alienforce.assets.ImageKey;
import com.alienforce.entities.GameObject;
import com.alienforce.entities.SelfDefendable;
import com.alienforce.motion.Position;
import com.alienforce.motion.Velocity;
import lombok.Getter;

import java.awt.Image;

import static com.alienforce.assets.AssetManager.getImage;

/// Player or alien projectile using the fourth missile sprite.
public class BulletLevel4 extends GameObject implements Bullet {

    private final static Image sprite = getImage(ImageKey.BULLET_4).get();

    @Getter
    private final SelfDefendable owner;

    // CONSTRUCTOR:
    /// Creates a `BulletLevel4` with the supplied configuration.
    ///
    /// @param position the world position
    /// @param velocity the movement vector
    /// @param rotationAngle the initial rotation in radians
    /// @param owner the entity that fired the bullet
    public BulletLevel4(final Position position, final Velocity velocity, final double rotationAngle, final SelfDefendable owner) {
        setPosition(position);
        setVelocity(velocity);
        setRotationAngle(rotationAngle);
        setRadius(5);
        setHealth(1);
        this.owner = owner;
    }

    /// Returns the image used to draw this object, or `null` if no sprite is available.
    ///
    /// @return the image used to draw this object, or `null` if no sprite is available
    @Override
    public Image getSprite() {
        return sprite;
    }
}
