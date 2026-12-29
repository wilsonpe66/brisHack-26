package com.alienforce.game;

import com.alienforce.utils.Constants;
import java.awt.Graphics;
import java.awt.Graphics2D;
import java.awt.RenderingHints;
import lombok.Builder;

/// Draws game content in a scaled logical viewport.
@FunctionalInterface
public interface ViewPort {

    /// Draws content using the transformed viewport graphics.
    ///
    /// @param graphics the graphics context to draw into
    /// @param viewPortData the viewport dimensions and scale
    void drawPrivate(final Graphics graphics, final ViewPortData viewPortData);

    /// Draws a centered viewport scaled to fit the window while preserving its aspect ratio.
    ///
    /// @param graphics the graphics context to draw into
    /// @param windowWidth the window width
    /// @param windowHeight the window height
    default void draw(final Graphics graphics, int windowWidth, int windowHeight) {
        final Graphics2D viewport = (Graphics2D) graphics.create();
        try {
            final double scale = Math.min(
                windowWidth / (double) Constants.WIDTH,
                windowHeight / (double) Constants.HEIGHT
            );
            final int viewportWidth = (int) Math.round(Constants.WIDTH * scale);
            final int viewportHeight = (int) Math.round(Constants.HEIGHT * scale);
            final int offsetX = (windowWidth - viewportWidth) / 2;
            final int offsetY = (windowHeight - viewportHeight) / 2;

            viewport.translate(offsetX, offsetY);
            viewport.scale(scale, scale);
            viewport.clipRect(0, 0, Constants.WIDTH, Constants.HEIGHT);
            viewport.setRenderingHint(
                RenderingHints.KEY_INTERPOLATION,
                RenderingHints.VALUE_INTERPOLATION_BILINEAR
            );

            drawPrivate(
                viewport,
                ViewPortData
                    .builder()
                    .windowWidth(windowWidth)
                    .windowHeight(windowHeight)
                    .scale(scale)
                    .viewPortWidth(viewportWidth)
                    .windowHeight(viewportHeight)
                    .build()
            );

        } finally {
            viewport.dispose();
        }
    }

    /// Creates a `ViewPortData` with the supplied configuration.
    ///
    /// @param viewPortWidth the view port width
    /// @param viewPortHeight the view port height
    /// @param windowWidth the window width
    /// @param windowHeight the window height
    /// @param scale the interpolation or scaling factor
    /// Describes the viewport dimensions, window dimensions, and scale.
    ///
    /// @param viewPortWidth the view port width
    /// @param viewPortHeight the view port height
    /// @param windowWidth the window width
    /// @param windowHeight the window height
    /// @param scale the interpolation or scaling factor
    @Builder(toBuilder = true)
    record ViewPortData(
        int viewPortWidth,
        int viewPortHeight,
        int windowWidth,
        int windowHeight,
        double scale
    ) {

    }
}
