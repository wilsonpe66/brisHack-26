package com.alienforce.assets;

import java.util.Optional;

/// Identifies an audio resource and its optional playback gain.
public interface SoundKey extends AssetKey {
    /// Returns the optional gain in decibels for this sound.
    ///
    /// @return the optional gain in decibels for this sound
    default Optional<Float> soundVolume() {
        return Optional.empty();
    }
}
