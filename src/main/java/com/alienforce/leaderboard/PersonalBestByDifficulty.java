package com.alienforce.leaderboard;

import com.alienforce.game.Difficulty;
import java.util.EnumMap;
import java.util.Map;

/// Maps each difficulty to a player's best recorded score at that difficulty.
public class PersonalBestByDifficulty extends EnumMap<Difficulty, PlayerScore> {

    /// Creates an empty personal-best map.
    public PersonalBestByDifficulty() {
        super(Difficulty.class);
    }

    /// Copies a personal-best map keyed by difficulty.
    ///
    /// @param map the scores to copy
    public PersonalBestByDifficulty(final EnumMap<Difficulty, ? extends PlayerScore> map) {
        super(map);
    }

    /// Copies a personal-best map keyed by difficulty.
    ///
    /// @param map the scores to copy
    public PersonalBestByDifficulty(final Map<Difficulty, ? extends PlayerScore> map) {
        super(map);
    }
}
