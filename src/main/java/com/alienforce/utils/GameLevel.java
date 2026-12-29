package com.alienforce.utils;

import lombok.Builder;

import java.util.Objects;

/// Stores the game level constants.
///
/// @param levelNumber The level number zero based.
/// @param alien       The alien constants.
/// @param bossAlien   the boss alien constants.
/// @author Peter Wilson
///
/// @param playerShootConstants the player shoot constants
@Builder(toBuilder = true)
public record GameLevel(
        int levelNumber,
        ShootConstants playerShootConstants,
        AlienConstants alien,
        AlienConstants bossAlien
) {

    /// Creates level settings, using the regular alien settings when boss settings are absent.
    ///
    /// @param levelNumber the zero-based level number
    /// @param playerShootConstants the player firing settings
    /// @param alien the regular alien settings
    /// @param bossAlien the boss settings, or `null` to reuse the regular alien settings
    public GameLevel {
        bossAlien = Objects.requireNonNullElse(bossAlien, alien);
    }
}
