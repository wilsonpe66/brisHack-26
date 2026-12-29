package com.alienforce.assets;

/// Identifies a resource stored in the application assets.
public interface AssetKey {
    /// Returns the classpath resource identifier.
    ///
    /// @return the classpath resource identifier
    String resourceId();
}
