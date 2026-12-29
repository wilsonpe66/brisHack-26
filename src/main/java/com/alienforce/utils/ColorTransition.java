package com.alienforce.utils;

import java.awt.Color;
import java.util.Collections;
import java.util.List;

/// Interpolates between colors in a configured gradient.
///
/// @param colors the colors
public record ColorTransition(
    List<Color> colors
) {

    /// Creates a gradient backed by an unmodifiable view of the supplied colors.
    ///
    /// @param colors at least two colors in transition order
    /// @throws IllegalArgumentException if the list is null or contains fewer than two colors
    public ColorTransition {
        if (colors == null || colors.size() < 2) {
            throw new IllegalArgumentException("color must not be at lease size 2.");
        }
        colors = Collections.unmodifiableList(colors);
    }

    /// Interpolates a single color channel between two endpoints.
    ///
    /// @param scale the interpolation or scaling factor
    /// @param startColor the start color
    /// @param endColor the end color
    /// @return the interpolated channel value
    private static double getColor(final double scale, double startColor, double endColor) {
        return (endColor - startColor) * scale + startColor;
    }

    /// Interpolates the red, green, blue, and alpha channels between two colors.
    ///
    /// @param scale the interpolation or scaling factor
    /// @param startColor the start color
    /// @param endColor the end color
    /// @return the interpolated color
    private static Color getColor(final double scale, final Color startColor, final Color endColor) {
        return new Color(
            (int) getColor(scale, startColor.getRed(), endColor.getRed()),
            (int) getColor(scale, startColor.getGreen(), endColor.getGreen()),
            (int) getColor(scale, startColor.getBlue(), endColor.getBlue()),
            (int) getColor(scale, startColor.getAlpha(), endColor.getAlpha())
        );
    }

    /// Selects a gradient segment and interpolates within it.
    ///
    /// @param scale the segment index plus the fractional progress within that segment
    /// @return the interpolated gradient color
    public Color getColor(final double scale) {
        final int index = Math.clamp((int) scale, 0, colors().size() - 2);
        return getColor(scale - index, colors.get(index), colors.get(index + 1));
    }
}
