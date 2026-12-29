package com.alienforce.game;

import java.util.Arrays;
import java.util.List;
import java.util.stream.Stream;

public enum Difficulty {
    EASY("Easy", 1.35),
    NORMAL("Normal", 1.0),
    HARD("Hard", 0.75);

    public static final List<String> labels = Stream.of(values())
        .map(Difficulty::label)
        .toList();

    private final String label;
    private final double spawnDelayMultiplier;

    Difficulty(final String label, final double spawnDelayMultiplier) {
        this.label = label;
        this.spawnDelayMultiplier = spawnDelayMultiplier;
    }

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

    public long scaleSpawnDelay(final long delay) {
        return Math.max(1, Math.round(delay * spawnDelayMultiplier));
    }

    public String label() {
        return label;
    }
}
