package com.alienforce.assets;

import java.util.Optional;

/// Identifies one-shot sound effects and their playback gain.
public enum SoundEffectKey implements SoundKey {
    SHOOT("shoot.wav"),
    EXPLOSION("explosion.wav", -8.0f),
    LEVEL_UP("level-up.wav"),
    GAME_OVER("game-over.wav"),
    TAKING_ON_DAMAGE("taking-on-damage.wav");

    final String resourceId;
    final Float soundVolume;

    /// Creates a `SoundEffectKey` with the supplied configuration.
    ///
    /// @param resourceId the resource id
    /// @param soundVolume the sound volume
    SoundEffectKey(final String resourceId, final Float soundVolume) {
        this.resourceId = resourceId;
        this.soundVolume = soundVolume;
    }

    /// Creates a `SoundEffectKey` with the supplied configuration.
    ///
    /// @param resourceId the resource id
    SoundEffectKey(final String resourceId) {
        this(resourceId, null);
    }

    /// Returns the classpath resource identifier.
    ///
    /// @return the classpath resource identifier
    @Override
    public String resourceId() {
        return resourceId;
    }

    /// Returns the optional gain in decibels for this sound.
    ///
    /// @return the optional gain in decibels for this sound
    @Override
    public Optional<Float> soundVolume() {
        return Optional.ofNullable(soundVolume);
    }
}
