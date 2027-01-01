package com.alienforce.leaderboard;

import com.alienforce.game.Difficulty;
import java.time.LocalDateTime;
import java.util.Objects;
import lombok.Builder;

/// Stores the player, difficulty, score, reached level, and time of a game.
///
/// @param name the player name
/// @param level the level
/// @param score the score
/// @param difficulty the game difficulty
/// @param createTime the create time
@Builder(toBuilder = true)
public record PlayerScore(
    String name,
    int level,
    int score,
    Difficulty difficulty,
    LocalDateTime createTime
) {

    /// Creates a score with defaults for a missing name, difficulty, or timestamp.
    ///
    /// @param name the player name, or `null` for `<UNKNOWN>`
    /// @param level the level reached
    /// @param score the final score
    /// @param difficulty the difficulty, or `null` for normal difficulty
    /// @param createTime the completion time, or `null` for the current time
    public PlayerScore {
        name = Objects.requireNonNullElse(name, "<UNKNOWN>");
        difficulty = Objects.requireNonNullElse(difficulty, Difficulty.NORMAL);
        createTime = Objects.requireNonNullElseGet(createTime, LocalDateTime::now);
    }
}
