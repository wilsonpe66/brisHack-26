package com.alienforce.leaderboard;

import com.alienforce.game.Difficulty;
import java.time.LocalDateTime;
import java.util.Objects;
import java.util.Optional;
import lombok.Builder;

@Builder(toBuilder = true)
public record PlayerData(
    String name,
    Difficulty difficulty,
    PersonalBestByDifficulty personalBestByDifficulty,
    Integer playCount,
    LocalDateTime lastPlayed
) {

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

    public void updatePersonalBest(final PlayerScore playerScore) {
        final PlayerScore personalBestScore = personalBestByDifficulty.get(difficulty);
        if (Optional.ofNullable(personalBestScore)
            .filter(playerScoreLocal -> playerScoreLocal.score() >= playerScore.score())
            .isEmpty()) {
            personalBestByDifficulty.put(difficulty, playerScore);
        }
    }
}
