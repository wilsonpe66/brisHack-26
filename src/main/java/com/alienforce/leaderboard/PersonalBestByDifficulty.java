package com.alienforce.leaderboard;

import com.alienforce.game.Difficulty;
import java.util.EnumMap;
import java.util.Map;

public class PersonalBestByDifficulty extends EnumMap<Difficulty, PlayerScore> {

    public PersonalBestByDifficulty() {
        super(Difficulty.class);
    }

    public PersonalBestByDifficulty(final EnumMap<Difficulty, ? extends PlayerScore> map) {
        super(map);
    }

    public PersonalBestByDifficulty(final Map<Difficulty, ? extends PlayerScore> map) {
        super(map);
    }
}
