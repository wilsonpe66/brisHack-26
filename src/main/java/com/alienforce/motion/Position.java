package com.alienforce.motion;

/// Stores an immutable two-dimensional world position.
///
/// @param x the horizontal coordinate
/// @param y the vertical coordinate
public record Position(
        double x,
        double y
) {
    public static final Position ZERO = new Position(0, 0);


    /// Returns the displacement from the supplied position to this position.
    ///
    /// @param position the world position
    /// @return the displacement from the supplied position to this position
    public Velocity minus(final Position position) {
        return new Velocity(x - position.x, y - position.y);
    }

    /// Returns the component-wise sum with the supplied vector.
    ///
    /// @param velocity the movement vector
    /// @return the component-wise sum with the supplied vector
    public Position add(final Velocity velocity) {
        return new Position(x + velocity.dx(), y + velocity.dy());
    }
}
