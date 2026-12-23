package com.alienforce.leaderboard;

import com.alienforce.game.Difficulty;
import java.time.LocalDateTime;
import java.util.Objects;
import lombok.Builder;

@Builder(toBuilder = true)
public record PlayerScore(
    String name,
    int level,
    int score,
    Difficulty difficulty,
    LocalDateTime createTime
) {

    public PlayerScore {
        name = Objects.requireNonNullElse(name, "<UNKNOWN>");
        difficulty = Objects.requireNonNullElse(difficulty, Difficulty.NORMAL);
        createTime = Objects.requireNonNullElseGet(createTime, LocalDateTime::now);
    }
}
