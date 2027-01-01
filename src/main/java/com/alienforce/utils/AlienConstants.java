package com.alienforce.utils;

import lombok.Builder;

/// Stores movement, spawn, aiming-timer, and firing settings for an alien type.
///
/// @param speed                Alien movement speed (px/frame)
/// @param spawnDelay           Time between alien spawns (after initial delay)
/// @param spawnInitialDelay    Wait time after game start before first alien appears
/// @param targetUpdateInterval Frames loaded into the target timer; velocity is currently recalculated every update
/// @param shootConstants the alien's bullet speed and firing timers
/// @author Peter Wilson
@Builder(toBuilder = true)
public record AlienConstants(
        ShootConstants shootConstants,
        double speed,
        int spawnDelay,
        int spawnInitialDelay,
        int targetUpdateInterval
) {
}
