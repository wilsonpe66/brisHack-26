package com.alienforce.entities;

import com.alienforce.motion.Position;
import com.alienforce.utils.Constants;

/// Wraps world positions across the screen boundaries.
public interface Wrappable {

    /// Returns the current world position.
    ///
    /// @return the current world position
    Position getPosition();

    /// Updates the world position.
    ///
    /// @param position the world position
    void setPosition(Position position);

    /// Wraps an object that crosses a screen boundary to the opposite edge.
    default void wrapPosition() {
        // check if off the screen - put to other side:
        if (!(getPosition() instanceof Position(var x, var y))) {
            return;
        }

        if (x < 0) {
            x = Constants.WIDTH;
        } else if (x > Constants.WIDTH) {
            x = 0;
        }

        if (y < 0) {
            y = Constants.HEIGHT;
        } else if (y > Constants.HEIGHT) {
            y = 0;
        }
        setPosition(new Position(x, y));
    }
}
