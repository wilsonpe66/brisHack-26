package com.alienforce.utils;

import lombok.Builder;

/// Stores projectile speed and the firing and post-spawn delay values.
///
/// @param shootCooldownFrames Alien frames between shots; player code uses this value as milliseconds
/// @param spawnNoShootFrames  Alien update frames before firing after spawn
/// @param bulletSpeed         Speed of bullets fired by the entity (px/frame)
/// @author Peter Wilson
@Builder(toBuilder = true)
public record ShootConstants(
        int shootCooldownFrames,
        int spawnNoShootFrames,
        int bulletSpeed
) {
}
