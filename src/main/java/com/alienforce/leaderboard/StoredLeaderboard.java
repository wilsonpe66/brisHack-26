package com.alienforce.leaderboard;

import com.alienforce.game.Difficulty;
import com.fasterxml.jackson.annotation.JsonInclude;
import java.util.List;
import java.util.Map;

/// Creates a `StoredLeaderboard` with the supplied configuration.
///
/// @param playerName              the player name
/// @param playerNames             the player names
/// @param leaderBoardByDifficulty the leader board by difficulty
/// @param playCounts              the play counts
/// @param playerDifficulties      the player difficulties
/// @param difficulty              the game difficulty Defines the JSON representation of player and leaderboard data.
@JsonInclude(JsonInclude.Include.ALWAYS)
record StoredLeaderboard(
    String playerName,
    List<String> playerNames,
    Map<Difficulty, LeaderBoard> leaderBoardByDifficulty,
    Map<String, Integer> playCounts,
    Map<String, Difficulty> playerDifficulties,
    Difficulty difficulty
) {

}
