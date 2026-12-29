package com.alienforce.assets;

/// Identifies looping audio resources.
public enum SoundLoopKey implements SoundKey {
    BACK_GROUND("background.wav"),
    THRUSTER("thruster.wav"),
    MENU_MUSIC("mixkit-fright-night-871.wav");

    final String resourceId;

    /// Creates a `SoundLoopKey` with the supplied configuration.
    ///
    /// @param resourceId the resource id
    SoundLoopKey(final String resourceId) {
        this.resourceId = resourceId;
    }

    /// Returns the classpath resource identifier.
    ///
    /// @return the classpath resource identifier
    @Override
    public String resourceId() {
        return resourceId;
    }
}
