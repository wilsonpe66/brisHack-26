package com.alienforce.game;

public enum Difficulty {
    EASY("Easy", 1.35),
    NORMAL("Normal", 1.0),
    HARD("Hard", 0.75);

    private final String label;
    private final double spawnDelayMultiplier;

    Difficulty(final String label, final double spawnDelayMultiplier) {
        this.label = label;
        this.spawnDelayMultiplier = spawnDelayMultiplier;
    }

    public long scaleSpawnDelay(final long delay) {
        return Math.max(1, Math.round(delay * spawnDelayMultiplier));
    }

    @Override
    public String toString() {
        return label;
    }
}
