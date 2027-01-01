package com.alienforce.leaderboard;

import com.alienforce.game.Difficulty;
import com.fasterxml.jackson.annotation.JsonInclude;
import java.util.List;
import java.util.Map;

/// Defines the JSON snapshot of the selected player, profiles, and difficulty rankings.
///
/// @param playerName the selected player name
/// @param leaderBoardByDifficulty the top-ten scores for each difficulty
/// @param playerDataMap the saved profiles keyed by player name
/// @param difficulty the active difficulty
@JsonInclude(JsonInclude.Include.ALWAYS)
record GameData(
    String playerName,
    Map<Difficulty, LeaderBoard> leaderBoardByDifficulty,
    Map<String, PlayerData> playerDataMap,
    Difficulty difficulty
) {

}
