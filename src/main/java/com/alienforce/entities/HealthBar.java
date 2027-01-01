package com.alienforce.entities;

import lombok.Getter;

/// Tracks the player health value displayed by the interface.
public class HealthBar implements Updatable {

    private final Player player; // the current player associated with the health

    @Getter
    private int displayedHealth; // the number shown on screen

    /// Creates a health snapshot that follows the supplied player.
    ///
    /// @param player the player whose health is tracked
    public HealthBar(final Player player) {
        this.player = player;
        this.displayedHealth = player.getHealth();
    }

    /// Advances this object by one update tick.
    @Override
    public void update() {
        displayedHealth = player.getHealth(); // add smooth health change transition?
    }
}
