package com.alienforce.game;

import com.alienforce.game.ViewPort.ViewPortData;
import com.alienforce.utils.Constants;
import java.awt.Color;
import java.awt.Graphics;
import java.util.Collection;
import java.util.Random;
import java.util.Set;
import java.util.stream.Collectors;
import java.util.stream.IntStream;

/// Draws a lazily generated star field.
public class Background {

    private final Random random = new Random();
    private final Lazy<Set<StarPosition>> stars = Lazy.of(() -> IntStream
        .range(0, random.nextInt(250, 600))
        .mapToObj(_ -> new StarPosition(
            random.nextInt(0, (int) (Constants.WIDTH * 1.3)), random.nextInt(0, Constants.HEIGHT)
        ))
        .collect(Collectors.toUnmodifiableSet()));

    /// Draws the background in the supplied viewport.
    ///
    /// @param graphics the graphics context to draw into
    /// @param viewPortData the viewport dimensions and scale
    public void drawBackground(final Graphics graphics, final ViewPortData viewPortData) {
        graphics.setColor(Color.WHITE);

        stars
            .get()
            .stream()
            .flatMap(Collection::stream)
            .forEach(star -> graphics.drawRect(
                (int) (star.x() * viewPortData.scale()), (int) (star.y() * viewPortData.scale()), 2, 2)
            );
    }

    /// Creates a `StarPosition` with the supplied configuration.
    ///
    /// @param x the horizontal coordinate
    /// @param y the vertical coordinate
    /// Stores the coordinates of a background star.
    ///
    /// @param x the horizontal coordinate
    /// @param y the vertical coordinate
    private record StarPosition(int x, int y) {

    }
}
