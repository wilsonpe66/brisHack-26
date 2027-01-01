package com.alienforce.leaderboard;

import com.alienforce.game.Difficulty;
import com.fasterxml.jackson.annotation.JsonInclude;
import java.util.List;
import java.util.Map;

/// Creates a `GameData` with the supplied configuration.
///
/// @param playerName              the player name
/// @param leaderBoardByDifficulty the leader board by difficulty
/// @param playerDataMap            the player data by player name.
/// @param difficulty              the game difficulty Defines the JSON representation of player and leaderboard data.
@JsonInclude(JsonInclude.Include.ALWAYS)
record GameData(
    String playerName,
    Map<Difficulty, LeaderBoard> leaderBoardByDifficulty,
    Map<String, PlayerData> playerDataMap,
    Difficulty difficulty
) {

}
