package com.alienforce.entities;

import com.alienforce.assets.AssetManager;
import com.alienforce.assets.ImageKey;
import com.alienforce.assets.SoundEffectKey;
import com.alienforce.assets.SoundManager;
import com.alienforce.entities.amo.Bullet;
import com.alienforce.motion.Position;
import com.alienforce.motion.Velocity;
import com.alienforce.utils.GameLevel;
import com.alienforce.utils.ShootConstants;
import java.awt.Image;
import java.util.List;
import java.util.Optional;
import java.util.stream.Stream;

/// Represents a tougher alien with a level-dependent firing pattern.
public class BossAlien extends Alien {

    private final static List<Image> sprites = Stream.of(
            ImageKey.ALIEN_BOSS_1, ImageKey.ALIEN_BOSS_2, ImageKey.ALIEN_BOSS_3,
            ImageKey.ALIEN_BOSS_4, ImageKey.ALIEN_BOSS_5
        )
        .map(AssetManager::getImage)
        .filter(Optional::isPresent)
        .map(Optional::get)
        .toList();

    /// Creates a boss alien with the supplied level, spawn position, velocity, and target player.
    ///
    /// @param gameLevel the current level configuration
    /// @param position the world position
    /// @param velocity the movement vector
    /// @param player the player targeted by movement and shooting
    public BossAlien(final GameLevel gameLevel, final Position position, final Velocity velocity, final Player player) {
        super(gameLevel, position, velocity, player);
        final double ss = .65 + .8 * Math.random();
        setRadius(60 * ss);
        setHealth(200);
        setScale(.2 * ss);
    }

    /// Returns the image used to draw this object, or `null` if no sprite is available.
    ///
    /// @return the image used to draw this object, or `null` if no sprite is available
    @Override
    public Image getSprite() {
        return sprites.get(Math.clamp((int) (gameLevel.levelNumber() * 0.294117647058823529412), 0, 4));
    }

    /// Returns bullets aimed at the player, or an empty stream while firing is unavailable.
    ///
    /// @return the fired bullets, or an empty stream when firing is unavailable
    public Stream<? extends Bullet> shoot() {
        if (shootCooldown > 0 || noShootTimer > 0 || player.isDead()) {
            return Stream.of();
        }

        final ShootConstants shootConstants = gameLevel.bossAlien().shootConstants();
        shootCooldown = shootConstants.shootCooldownFrames();

        // atan2(dy, dx) calculates the angle from this alien to the player
        final Position playerPosition = getPosition();
        final Velocity bulletVelocityInit = player.getPosition().minus(playerPosition);
        final double angle = bulletVelocityInit.getRotation();
        setRotationAngle(angle); // face the player when shooting
        final double bulletSpeed = shootConstants.bulletSpeed();
        return switch (gameLevel.levelNumber()) {
            case 0, 1, 2, 3, 4, 5 -> getSupperShoot(playerPosition, getRadius(), bulletSpeed, angle);
            case 6, 7, 8 -> getSupperDuperShoot(playerPosition, getRadius(), bulletSpeed, angle);
            case 9, 10, 11 -> getSupperDuper2Shoot(playerPosition, getRadius(), bulletSpeed, angle);
            case 12, 13, 14 -> getSupperDuper3Shoot(playerPosition, getRadius(), bulletSpeed, angle);
            default -> getSupperDuper4Shoot(playerPosition, getRadius(), bulletSpeed, angle);
        };
    }

    /// Handles a collision with another object.
    ///
    /// @param collidable the other object in the collision
    @Override
    public void collide(final Collidable collidable) {
        final int health = getHealth();
        switch (collidable) {
            case Bullet bullet when (bullet.getOwner() == this) -> {
            }
            case Bullet bullet when (bullet.getOwner() instanceof Player) -> setHealth(health - 20);
            case Bullet bullet when (bullet.getOwner() instanceof Alien) -> setHealth(health - 2);
            case Asteroid _ -> setHealth(health - 50);
            case Alien _ -> setHealth(health - 10);
            case null -> {
            }
            default -> die();
        }

        if (isDead()) {
            SoundManager.play(SoundEffectKey.EXPLOSION);
        }
    }
}
