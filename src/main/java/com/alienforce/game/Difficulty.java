package com.alienforce.game;

import java.util.Arrays;
import java.util.List;
import java.util.stream.Stream;

/// Defines difficulty labels and spawn-delay multipliers.
public enum Difficulty {
    EASY("Easy", 1.35),
    NORMAL("Normal", 1.0),
    HARD("Hard", 0.75);

    public static final List<String> labels = Stream.of(values())
        .map(Difficulty::label)
        .toList();

    private final String label;
    private final double spawnDelayMultiplier;

    /// Associates a display label and spawn-delay multiplier with a difficulty.
    ///
    /// @param label the label shown in the selection dialog and HUD
    /// @param spawnDelayMultiplier the factor applied to entity spawn delays
    Difficulty(final String label, final double spawnDelayMultiplier) {
        this.label = label;
        this.spawnDelayMultiplier = spawnDelayMultiplier;
    }

    /// Resolves a difficulty by enum name or display label, returning `null` if unmatched.
    ///
    /// @param selectedItem the selected item
    /// @return the matching difficulty, or `null` if unmatched
    public static Difficulty valueFromLabel(final String selectedItem) {
        final var ret = Arrays.stream(values())
            .filter(s -> s.name().equals(selectedItem))
            .findFirst();
        if (ret.isPresent()) {
            return ret.get();
        }

        final int index = labels.indexOf(selectedItem);
        if (index < 0) {
            return null;
        }
        return values()[index];
    }

    /// Scales a spawn delay for this difficulty, with a minimum of one millisecond.
    ///
    /// @param delay the delay
    /// @return the scaled delay in milliseconds, at least one
    public long scaleSpawnDelay(final long delay) {
        return Math.max(1, Math.round(delay * spawnDelayMultiplier));
    }

    /// Returns the display label for this difficulty.
    ///
    /// @return the display label for this difficulty
    public String label() {
        return label;
    }
}
