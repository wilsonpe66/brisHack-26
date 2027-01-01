package com.alienforce.leaderboard;

import com.alienforce.game.Difficulty;
import java.time.LocalDateTime;
import java.util.Objects;
import java.util.Optional;
import lombok.Builder;

/// Stores a player's preferences, play history, and personal bests by difficulty.
///
/// @param name the player's stored name
/// @param difficulty the player's saved difficulty, defaulting to normal
/// @param personalBestByDifficulty the player's best score at each difficulty
/// @param playCount the number of started games, defaulting to zero
/// @param lastPlayed the start time of the most recent game, if any
@Builder(toBuilder = true)
public record PlayerData(
    String name,
    Difficulty difficulty,
    PersonalBestByDifficulty personalBestByDifficulty,
    Integer playCount,
    LocalDateTime lastPlayed
) {

    /// Normalizes the name and fills missing preferences and statistics.
    public PlayerData {
        if (name != null) {
            name = name.trim();
        }
        difficulty = Objects.requireNonNullElse(difficulty, Difficulty.NORMAL);
        playCount = Objects.requireNonNullElse(playCount, 0);
        personalBestByDifficulty = Objects.requireNonNullElseGet(
            personalBestByDifficulty, PersonalBestByDifficulty::new
        );
    }

    /// Replaces the best score at this profile's difficulty when the new score is higher.
    ///
    /// @param playerScore the newly completed game score
    public void updatePersonalBest(final PlayerScore playerScore) {
        final PlayerScore personalBestScore = personalBestByDifficulty.get(difficulty);
        if (Optional.ofNullable(personalBestScore)
            .filter(playerScoreLocal -> playerScoreLocal.score() >= playerScore.score())
            .isEmpty()) {
            personalBestByDifficulty.put(difficulty, playerScore);
        }
    }
}
