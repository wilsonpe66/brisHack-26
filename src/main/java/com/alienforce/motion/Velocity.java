package com.alienforce.motion;

/// Stores an immutable two-dimensional displacement per update.
///
/// @param dx the horizontal displacement
/// @param dy the vertical displacement
public record Velocity(
        double dx,
        double dy
) {

    public static final Velocity ZERO = new Velocity(0, 0);

    /// Creates a velocity from an angle in radians and a speed.
    ///
    /// @param angle the direction in radians
    /// @param speed the movement speed per update
    /// @return the velocity with the requested direction and magnitude
    public static Velocity fromAngleAndSpeed(final double angle, final double speed) {
        return new Velocity(Math.cos(angle) * speed, Math.sin(angle) * speed);
    }

    /// Returns a velocity multiplied by the supplied scale.
    ///
    /// @param scale the interpolation or scaling factor
    /// @return a velocity multiplied by the supplied scale
    public Velocity scale(final double scale) {
        return new Velocity(dx * scale, dy * scale);
    }

    /// Returns the component-wise sum with the supplied vector.
    ///
    /// @param velocity the movement vector
    /// @return the component-wise sum with the supplied vector
    public Velocity add(final Velocity velocity) {
        return new Velocity(dx + velocity.dx, dy + velocity.dy);
    }

    /// Returns the velocity direction in radians using `atan2`.
    ///
    /// @return the velocity direction in radians using `atan2`
    public double getRotation() {
        return Math.atan2(dy, dx);
    }

    /// Returns the Euclidean magnitude of the velocity.
    ///
    /// @return the Euclidean magnitude of the velocity
    public double getSpeed() {
        return Math.sqrt(dx * dx + dy * dy);
    }
}
