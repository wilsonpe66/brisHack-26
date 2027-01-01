package com.alienforce.entities;

import com.alienforce.assets.AssetManager;
import com.alienforce.assets.ImageKey;
import com.alienforce.assets.SoundEffectKey;
import com.alienforce.assets.SoundLoopKey;
import com.alienforce.assets.SoundManager;
import com.alienforce.assets.SuperClip;
import com.alienforce.entities.amo.Bullet;
import com.alienforce.game.Difficulty;
import com.alienforce.game.WorldState;
import com.alienforce.input.InputHandler;
import com.alienforce.motion.Position;
import com.alienforce.motion.Velocity;
import com.alienforce.utils.Constants;
import com.alienforce.utils.GameLevel;
import com.alienforce.utils.PiConstants;
import java.awt.Image;
import java.util.List;
import java.util.Optional;
import java.util.concurrent.TimeUnit;
import java.util.function.Predicate;
import java.util.stream.Stream;
import lombok.Getter;
import lombok.Setter;

/// Controls the player ship, movement, score, and firing stamina.
public class Player extends GameObject implements Wrappable, SelfDefendable {

    private final static List<Image> sprites = Stream.of(
            ImageKey.SPACE_SHIP_1, ImageKey.SPACE_SHIP_2, ImageKey.SPACE_SHIP_3,
            ImageKey.SPACE_SHIP_4, ImageKey.SPACE_SHIP_5, ImageKey.SPACE_SHIP_6
        )
        .map(AssetManager::getImage)
        .filter(Optional::isPresent)
        .map(Optional::get)
        .toList();

    private static final long MAX_CONTINUOUS_FIRE_NANOS = TimeUnit.SECONDS.toNanos(10);
    private static final long CONTINUOUS_FIRE_COOLDOWN_NANOS = TimeUnit.SECONDS.toNanos(3);
    private final WorldState worldState;
    @Getter
    private final InputHandler inputHandler;
    long lastShotTime = 0;
    private long continuousFireRemainingNanos = MAX_CONTINUOUS_FIRE_NANOS;
    private long continuousFireCooldownEndsAtNanos = 0;
    private long lastContinuousFireUpdateNanos = System.nanoTime();
    private boolean continuousFireWasActive = false;
    @Getter
    @Setter
    private int score;

    // CONSTRUCTOR:
    /// Creates a `Player` with the supplied configuration.
    ///
    /// @param worldState the world containing the entity
    /// @param position the world position
    /// @param inputHandler the source of player input
    public Player(final WorldState worldState, final Position position, final InputHandler inputHandler) {
        this.worldState = worldState;
        this.inputHandler = inputHandler;
        setPosition(position);
        setVelocity(Velocity.ZERO);
        setRotationAngle(-PiConstants.PID2); // straight up in radians
        setRadius(25);
        setHealth(100);
        setScale(0.5); // make player sprite smaller
        score = 0;
    }

    /// Returns the ship image index for the supplied level.
    ///
    /// @param levelNumber the level number
    /// @return the ship image index for the supplied level
    public static int getShipNumber(final int levelNumber) {
        return Math.clamp((int) (levelNumber / 2.8), 0, 5);
    }

    /// Returns the selected player name.
    ///
    /// @return the selected player name
    public String name() {
        return worldState.getLeaderBoardStore().playerName();
    }

    /// Adds the supplied amount to the player score.
    ///
    /// @param offset the offset
    public void incrementScore(final int offset) {
        score += offset;
    }

    /// Returns the remaining continuous-fire stamina percentage.
    ///
    /// @return the remaining continuous-fire stamina percentage
    public int getStamina() {
        return (int) Math.round(100.0 * continuousFireRemainingNanos / MAX_CONTINUOUS_FIRE_NANOS);
    }

    /// Reports whether continuous fire is cooling down.
    ///
    /// @return whether continuous fire is cooling down
    public boolean isContinuousFireCoolingDown() {
        return continuousFireCooldownEndsAtNanos > 0;
    }

    /// Returns the remaining cooldown rounded up to whole seconds.
    ///
    /// @return the remaining cooldown rounded up to whole seconds
    public int getContinuousFireCooldownSeconds() {
        if (!isContinuousFireCoolingDown()) {
            return 0;
        }

        final long remainingNanos = Math.max(0, continuousFireCooldownEndsAtNanos - System.nanoTime());
        return (int) Math.ceil((double) remainingNanos / TimeUnit.SECONDS.toNanos(1));
    }

    /// Reports whether continuous fire may shoot this frame. Easy mode has no stamina limit;
    /// other modes drain or recharge stamina at one second per real second and impose a
    /// three-second cooldown after depletion.
    ///
    /// @param requested whether continuous fire is requested for this frame
    /// @return `true` if continuous fire can shoot this frame
    public boolean updateContinuousFire(final boolean requested) {
        final long now = System.nanoTime();
        final long elapsed = Math.max(0, now - lastContinuousFireUpdateNanos);
        lastContinuousFireUpdateNanos = now;

        if (worldState.getDifficulty() == Difficulty.EASY) {
            return requested;
        }

        if (isContinuousFireCoolingDown()) {
            continuousFireWasActive = false;
            if (now < continuousFireCooldownEndsAtNanos) {
                return false;
            }

            continuousFireCooldownEndsAtNanos = 0;
            continuousFireRemainingNanos = MAX_CONTINUOUS_FIRE_NANOS;
        } else if (continuousFireWasActive) {
            continuousFireRemainingNanos = Math.max(0, continuousFireRemainingNanos - elapsed);
            if (continuousFireRemainingNanos == 0) {
                continuousFireCooldownEndsAtNanos = now + CONTINUOUS_FIRE_COOLDOWN_NANOS;
                continuousFireWasActive = false;
                return false;
            }
        } else {
            continuousFireRemainingNanos = Math.min(
                MAX_CONTINUOUS_FIRE_NANOS,
                continuousFireRemainingNanos + elapsed
            );
        }

        continuousFireWasActive = requested;
        return requested;
    }

    /// Prevents paused wall-clock time from draining or recharging continuous-fire stamina.
    public void suspendContinuousFireTimer() {
        lastContinuousFireUpdateNanos = System.nanoTime();
        continuousFireWasActive = false;
    }

    /// Advances this object by one update tick.
    @Override
    public void update() {
        // respond to input: thrust (W/Up) and rotation (A/D)
        final Velocity velocity = getVelocity();
        if (inputHandler.isUpPressed()) {
            SoundManager.play(SoundLoopKey.THRUSTER);
            Velocity v = velocity.add(Velocity.fromAngleAndSpeed(getRotationAngle(), Constants.PLAYER_ACCELERATION));
            final double speed = v.getSpeed();
            // Cap speed: scale the velocity vector down to MAX_PLAYER_SPEED
            // while preserving direction
            if (speed > Constants.MAX_PLAYER_SPEED) {
                v = v.scale(Constants.MAX_PLAYER_SPEED / speed);
            }
            setVelocity(v);
        } else {
            SoundManager.stop(SoundLoopKey.THRUSTER);
            // decay velocity when thrust is not pressed
            Velocity v = velocity.scale(Constants.PLAYER_VELOCITY_DECAY);
            if (v.getSpeed() < .01) {
                v = Velocity.ZERO;
            }
            setVelocity(v);
        }
        if (inputHandler.isLeftPressed()) {
            setRotationAngle(getRotationAngle() - Constants.ROTATION_SPEED);
        }
        if (inputHandler.isRightPressed()) {
            setRotationAngle(getRotationAngle() + Constants.ROTATION_SPEED);
        }

        // update position according to velocity:
        setPosition(getPosition().add(velocity));
        wrapPosition();

        // Normalise angle to [0, 2π) to prevent unbounded growth from continuous rotation
        double normalized = getRotationAngle() % (Math.PI * 2);
        if (normalized < 0) {
            normalized += Math.PI * 2;
        }
        setRotationAngle(normalized);
    }

    /// Returns the bullets fired this frame, or an empty stream when firing is unavailable.
    ///
    /// @return the fired bullets, or an empty stream when firing is unavailable
    @Override
    public Stream<Bullet> shoot() {
        final long currentTime = System.currentTimeMillis();
        final GameLevel gameLevel = worldState.gameLevel();

        if (currentTime - lastShotTime < gameLevel.playerShootConstants().shootCooldownFrames()) {
            return Stream.empty();
        }

        lastShotTime = currentTime;
        return shootIgnoreCoolDown();
    }

    /// Creates the level-specific bullet pattern without checking the normal shot cooldown.
    ///
    /// @return the bullets for the current level firing pattern
    public Stream<Bullet> shootIgnoreCoolDown() {
        final double angle = getRotationAngle(); // radians
        final GameLevel gameLevel = worldState.gameLevel();

        AssetManager.getClip(SoundEffectKey.SHOOT)
            .filter(Predicate.not(SuperClip::isRunning))
            .ifPresent(_ -> SoundManager.play(SoundEffectKey.SHOOT));

        final int speed = gameLevel.playerShootConstants().bulletSpeed();
        return switch (gameLevel.levelNumber()) {
            case 0, 1 -> getSingleShoot(getPosition(), getRadius(), speed, angle);
            case 2 -> getSupperShoot(getPosition(), getRadius(), speed, angle);
            case 3, 4, 5, 6 -> getSupperDuperShoot(getPosition(), getRadius(), speed, angle);
            case 7, 8 -> getSupperDuper2Shoot(getPosition(), getRadius(), speed, angle);
            case 9, 10 -> getSupperDuper3Shoot(getPosition(), getRadius(), speed, angle);
            default -> getSupperDuper4Shoot(getPosition(), getRadius(), speed, angle);
        };
    }

    /// Returns the image used to draw this object, or `null` if no sprite is available.
    ///
    /// @return the image used to draw this object, or `null` if no sprite is available
    @Override
    public Image getSprite() {
        return sprites.get(getShipNumber(worldState.gameLevel().levelNumber()));
    }

    /// Handles a collision with another object.
    ///
    /// @param collidable the other object in the collision
    @Override
    public void collide(final Collidable collidable) {
        SoundManager.play(SoundEffectKey.TAKING_ON_DAMAGE);
        final int health = getHealth();
        switch (collidable) {
            case Player _ -> throw new RuntimeException("PLAYER HIT PLAYER?!?!?");
            case Asteroid _ -> setHealth(Math.max(health - 10, 0));
            case Alien _ -> setHealth(Math.max(health - 40, 0));
            case Bullet bullet when (bullet.getOwner() instanceof Alien) -> setHealth(Math.max(health - 2, 0));
            case Bullet _ -> {
            }
            case null -> {
            }
            default -> die();
        }

        if (isDead()) {
            SoundManager.stop(SoundLoopKey.THRUSTER);
            SoundManager.play(SoundEffectKey.GAME_OVER);
        }
    }
}
