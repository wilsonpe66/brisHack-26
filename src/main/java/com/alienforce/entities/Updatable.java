package com.alienforce.entities;

/// Advances state during a game update.
public interface Updatable {

    // every object that implements Updatable must implement their form of update()
    /// Advances this object by one update tick.
    void update(); // is called every frame
}
