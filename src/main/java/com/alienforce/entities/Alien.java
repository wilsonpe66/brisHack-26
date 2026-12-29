package com.alienforce.entities;

import static com.alienforce.assets.AssetManager.getImage;

import com.alienforce.assets.ImageKey;
import com.alienforce.assets.SoundEffectKey;
import com.alienforce.assets.SoundManager;
import com.alienforce.entities.amo.Bullet;
import com.alienforce.game.Game;
import com.alienforce.game.WorldState;
import com.alienforce.motion.Position;
import com.alienforce.motion.Velocity;
import com.alienforce.utils.AlienConstants;
import com.alienforce.utils.GameLevel;
import com.alienforce.utils.ShootConstants;
import java.awt.Image;
import java.util.Objects;
import java.util.stream.Stream;

/// Tracks the player and fires bullets using the current level settings.
public class Alien extends GameObject implements Wrappable, SelfDefendable {

    private final static Image sprite = getImage(ImageKey.ALIEN).get();

    protected final GameLevel gameLevel;

    protected final Player player;
    /// Frames until the alien can shoot again (slower than player).
    protected int shootCooldown;
    /// Grace period after spawning before the alien starts shooting. Gives the player a brief window to react to a new alien.
    protected int noShootTimer;
    /// Frames until we next recalculate velocity direction towards the player. This makes alien movement "steppy" rather than perfectly smooth tracking.
    protected int targetUpdateTimer;

    /// Spawn from side of screen with given position and initial velocity.
    ///
    /// @param gameLevel the current level configuration
    /// @param position the world position
    /// @param velocity the movement vector
    /// @param player the player associated with this operation
    public Alien(final GameLevel gameLevel, final Position position, final Velocity velocity, final Player player) {
        super();
        Objects.requireNonNull(gameLevel, "worldState can not be null");
        Objects.requireNonNull(position, "position can not be null");
        Objects.requireNonNull(velocity, "velocity can not be null");
        Objects.requireNonNull(player, "player can not be null");

        this.gameLevel = gameLevel;
        this.player = player;
        setPosition(position);
        setVelocity(velocity);
        setRotationAngle(velocity.getRotation());
        final double ss = 1 + .5 * Math.random();
        setRadius(20);
        setHealth(100);
        setScale(0.5);
        shootCooldown = 0;
        noShootTimer = gameLevel.alien().shootConstants().spawnNoShootFrames();
        targetUpdateTimer = 0;
    }

    /// Returns bullets aimed at the player, or an empty stream while firing is unavailable.
    ///
    /// @return the fired bullets, or an empty stream when firing is unavailable
    @Override
    public Stream<? extends Bullet> shoot() {
        if (shootCooldown > 0 || noShootTimer > 0 || player.isDead()) {
            return Stream.of();
        }

        final ShootConstants shootConstants = gameLevel.alien().shootConstants();
        shootCooldown = shootConstants.shootCooldownFrames();

        // atan2(dy, dx) calculates the angle from this alien to the player
        final Position playerPosition = getPosition();
        final Velocity bulletVelocityInit = player.getPosition().minus(playerPosition);
        final double angle = bulletVelocityInit.getRotation();
        setRotationAngle(angle); // face the player when shooting

        return getSingleShoot(playerPosition, getRadius(), shootConstants.bulletSpeed(), angle);
    }

    /// Advances this object by one update tick.
    @Override
    public void update() {
        if (shootCooldown > 0) {
            shootCooldown--;
        }
        if (noShootTimer > 0) {
            noShootTimer--;
        }
        final double targetAngle = player.getPosition().minus(getPosition()).getRotation();
        final AlienConstants alienConstants = gameLevel.alien();
        setVelocity(Velocity.fromAngleAndSpeed(targetAngle, alienConstants.speed()));
        final double reservationRationFactor = .2;
        setRotationAngle((reservationRationFactor * getRotationAngle() + (1-reservationRationFactor) * targetAngle));

        targetUpdateTimer--;
        if (targetUpdateTimer <= 0 && player.isAlive()) {
            targetUpdateTimer = alienConstants.targetUpdateInterval();
        }
        // update position according to velocity:
        setPosition(getPosition().add(getVelocity()));
        wrapPosition();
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
        switch (collidable) {
            case Bullet bullet when (bullet.getOwner() == this) -> {
            }
            case null -> {
            }
            default -> die();
        }

        if (isDead()) {
            SoundManager.play(SoundEffectKey.EXPLOSION);
        }
    }
}
