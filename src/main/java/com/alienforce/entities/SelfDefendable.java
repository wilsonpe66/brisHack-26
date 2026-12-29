package com.alienforce.entities;

import com.alienforce.entities.amo.Bullet;
import com.alienforce.entities.amo.BulletLevel1;
import com.alienforce.entities.amo.BulletLevel2;
import com.alienforce.entities.amo.BulletLevel3;
import com.alienforce.entities.amo.BulletLevel4;
import com.alienforce.entities.amo.BulletLevel5;
import com.alienforce.entities.amo.BulletLevel6;
import com.alienforce.motion.Position;
import com.alienforce.motion.Velocity;
import com.alienforce.utils.PiConstants;

import java.util.stream.Stream;

/// Creates bullets and supplies progressively wider firing patterns.
public interface SelfDefendable {

    double ANGEL_OFFSET_THETA = .1;

    /// Returns the bullets fired this frame, or an empty stream when firing is unavailable.
    ///
    /// @return the fired bullets, or an empty stream when firing is unavailable
    Stream<? extends Bullet> shoot();

    /// Creates a single forward bullet.
    ///
    /// @param playerPosition the firing origin in world coordinates
    /// @param radius the distance from the firing origin
    /// @param speed the movement speed per update
    /// @param angle the direction in radians
    /// @return a stream containing one bullet
    default Stream<Bullet> getSingleShoot(final Position playerPosition, final double radius, final double speed, final double angle) {
        return Stream.of(
                new BulletLevel1(
                        playerPosition.add(Velocity.fromAngleAndSpeed(angle, radius)),
                        Velocity.fromAngleAndSpeed(angle, speed),
                        angle, this
                )
        );
    }

    /// Adds two narrowly angled bullets to the single-shot pattern.
    ///
    /// @param playerPosition the firing origin in world coordinates
    /// @param radius the distance from the firing origin
    /// @param speed the movement speed per update
    /// @param angle the direction in radians
    /// @return a stream containing the three-bullet pattern
    default Stream<Bullet> getSupperShoot(final Position playerPosition, final double radius, final double speed, final double angle) {
        return Stream.concat(
                getSingleShoot(playerPosition, radius, speed, angle),
                Stream.of(
                        new BulletLevel2(
                                playerPosition.add(Velocity.fromAngleAndSpeed(angle - ANGEL_OFFSET_THETA, radius)),
                                Velocity.fromAngleAndSpeed(angle - ANGEL_OFFSET_THETA, 1.5 * speed),
                                angle - ANGEL_OFFSET_THETA, this
                        ),
                        new BulletLevel2(
                                playerPosition.add(Velocity.fromAngleAndSpeed(angle + ANGEL_OFFSET_THETA, radius)),
                                Velocity.fromAngleAndSpeed(angle + ANGEL_OFFSET_THETA, 1.5 * speed),
                                angle + ANGEL_OFFSET_THETA, this
                        )
                )
        );
    }

    /// Adds two diagonal bullets to the preceding firing pattern.
    ///
    /// @param playerPosition the firing origin in world coordinates
    /// @param radius the distance from the firing origin
    /// @param speed the movement speed per update
    /// @param angle the direction in radians
    /// @return a stream containing the five-bullet pattern
    default Stream<Bullet> getSupperDuperShoot(final Position playerPosition, final double radius, final double speed, final double angle) {
        return Stream.concat(
                getSupperShoot(playerPosition, radius, speed, angle),
                Stream.of(
                        new BulletLevel3(
                                playerPosition.add(Velocity.fromAngleAndSpeed(angle - PiConstants.PID4, radius)),
                                Velocity.fromAngleAndSpeed(angle - PiConstants.PID4, speed),
                                angle - PiConstants.PID4, this
                        ),
                        new BulletLevel3(
                                playerPosition.add(Velocity.fromAngleAndSpeed(angle + PiConstants.PID4, radius)),
                                Velocity.fromAngleAndSpeed(angle + PiConstants.PID4, speed),
                                angle + PiConstants.PID4, this
                        )
                )
        );
    }

    /// Adds two bullets offset by 30 degrees to the preceding firing pattern.
    ///
    /// @param playerPosition the firing origin in world coordinates
    /// @param radius the distance from the firing origin
    /// @param speed the movement speed per update
    /// @param angle the direction in radians
    /// @return a stream containing the seven-bullet pattern
    default Stream<Bullet> getSupperDuper2Shoot(final Position playerPosition, final double radius, final double speed, final double angle) {
        return Stream.concat(
                getSupperDuperShoot(playerPosition, radius, speed, angle),
                Stream.of(
                        new BulletLevel4(
                                playerPosition.add(Velocity.fromAngleAndSpeed(angle - PiConstants.PID6, radius)),
                                Velocity.fromAngleAndSpeed(angle - PiConstants.PID6, speed),
                                angle - PiConstants.PID6, this
                        ),
                        new BulletLevel4(
                                playerPosition.add(Velocity.fromAngleAndSpeed(angle + PiConstants.PID6, radius)),
                                Velocity.fromAngleAndSpeed(angle + PiConstants.PID6, speed),
                                angle + PiConstants.PID6, this
                        )
                )
        );
    }

    /// Adds two sideways bullets at half speed to the preceding firing pattern.
    ///
    /// @param playerPosition the firing origin in world coordinates
    /// @param radius the distance from the firing origin
    /// @param speed the movement speed per update
    /// @param angle the direction in radians
    /// @return a stream containing the nine-bullet pattern
    default Stream<Bullet> getSupperDuper3Shoot(final Position playerPosition, final double radius, final double speed, final double angle) {
        return Stream.concat(
                getSupperDuper2Shoot(playerPosition, radius, speed, angle),
                Stream.of(
                        new BulletLevel5(
                                playerPosition.add(Velocity.fromAngleAndSpeed(angle - PiConstants.PID2, radius)),
                                Velocity.fromAngleAndSpeed(angle - PiConstants.PID2, speed / 2),
                                angle - PiConstants.PID2, this
                        ),
                        new BulletLevel5(
                                playerPosition.add(Velocity.fromAngleAndSpeed(angle + PiConstants.PID2, radius)),
                                Velocity.fromAngleAndSpeed(angle + PiConstants.PID2, speed / 2),
                                angle + PiConstants.PID2, this
                        )
                )
        );
    }

    /// Adds a rear-facing bullet at half speed to the preceding firing pattern.
    ///
    /// @param playerPosition the firing origin in world coordinates
    /// @param radius the distance from the firing origin
    /// @param speed the movement speed per update
    /// @param angle the direction in radians
    /// @return a stream containing the ten-bullet pattern
    default Stream<Bullet> getSupperDuper4Shoot(final Position playerPosition, final double radius, final double speed, final double angle) {
        return Stream.concat(
                getSupperDuper3Shoot(playerPosition, radius, speed, angle),
                Stream.of(
                        new BulletLevel6(
                                playerPosition.add(Velocity.fromAngleAndSpeed(angle - Math.PI, radius)),
                                Velocity.fromAngleAndSpeed(angle - -Math.PI, speed / 2),
                                angle - Math.PI, this
                        )
                )
        );
    }

}
