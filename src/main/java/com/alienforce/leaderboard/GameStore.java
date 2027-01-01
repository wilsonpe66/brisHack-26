package com.alienforce.leaderboard;

import com.alienforce.game.Difficulty;
import com.fasterxml.jackson.annotation.JsonIgnore;
import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.time.LocalDateTime;
import java.util.EnumMap;
import java.util.HashMap;
import java.util.Map;
import java.util.Objects;
import java.util.Optional;
import java.util.Set;
import java.util.function.Function;
import java.util.stream.Collectors;
import java.util.stream.Stream;
import lombok.Builder;
import tools.jackson.databind.ObjectMapper;
import tools.jackson.databind.SerializationFeature;
import tools.jackson.databind.cfg.DateTimeFeature;
import tools.jackson.databind.json.JsonMapper;

/// Persists player profiles and separate top-ten leaderboards for each difficulty as JSON.
@Builder(toBuilder = true)
public final class GameStore {

    private static final int MAX_RECORDS = 10;
    private static final ObjectMapper OBJECT_MAPPER = JsonMapper
        .builder()
        .disable(DateTimeFeature.WRITE_DATES_AS_TIMESTAMPS)
        .enable(SerializationFeature.INDENT_OUTPUT)
        .build();

    @JsonIgnore
    private final Path file;
    private final Map<Difficulty, LeaderBoard> leaderBoardByDifficulty;
    private final Map<String, PlayerData> playerDataMap;
    private String playerName;
    private Difficulty difficulty;

    /// Creates a store from the JSON path and its current in-memory game data.
    ///
    /// @param file                    the JSON storage path
    /// @param leaderBoardByDifficulty the score rankings keyed by difficulty
    /// @param playerDataMap           the profiles keyed by player name
    /// @param playerName              the selected player name, if any
    /// @param difficulty              the active difficulty
    private GameStore(
        final Path file,
        final Map<Difficulty, LeaderBoard> leaderBoardByDifficulty,
        final Map<String, PlayerData> playerDataMap,
        final String playerName,
        final Difficulty difficulty
    ) {
        this.file = file;
        this.playerName = playerName;
        this.difficulty = Objects.requireNonNullElse(difficulty, Difficulty.NORMAL);
        this.leaderBoardByDifficulty = leaderBoardByDifficulty;
        this.playerDataMap = playerDataMap;
    }

    /// Loads stored player data, or creates an empty store when the file is absent.
    ///
    /// @return the loaded or newly initialized store
    public static GameStore load() {
        final Path file = Path.of(
            System.getProperty("user.home", "."),
            ".alien-force",
            ".alien-force-leaderboard.json"
        );
        if (!Files.exists(file)) {
            final Map<Difficulty, LeaderBoard> leaderBoardByDifficulty = Stream.of(Difficulty.values())
                .collect(Collectors.toMap(Function.identity(), _ -> LeaderBoard.builder().build()));
            return GameStore
                .builder()
                .file(file)
                .leaderBoardByDifficulty(leaderBoardByDifficulty)
                .playerDataMap(new HashMap<>())
                .difficulty(Difficulty.NORMAL)
                .build();
        }

        try {
            final GameData stored = OBJECT_MAPPER.readValue(file.toFile(), GameData.class);
            final String playerName = stored.playerName();
            final Map<String, PlayerData> playerDataMap = stored.playerDataMap();
            if (isValidName(playerName) && !containsName(playerDataMap, playerName)) {
                final String trimmedPlayerName = playerName.trim();
                playerDataMap.put(trimmedPlayerName, PlayerData.builder().name(trimmedPlayerName).build());
            }
            final var playerData = Optional.ofNullable(playerDataMap.get(playerName));
            final String selectedName = playerData.map(PlayerData::name).orElse(null);
            final Difficulty legacyDifficulty = Objects.requireNonNullElse(stored.difficulty(), Difficulty.NORMAL);
            return GameStore
                .builder()
                .file(file)
                .playerName(selectedName)
                .leaderBoardByDifficulty(normalizeLeaderBoards(stored.leaderBoardByDifficulty()))
                .playerDataMap(playerDataMap)
                .difficulty(playerData.map(PlayerData::difficulty).orElse(legacyDifficulty))
                .build();
        } catch (RuntimeException exception) {
            throw new RuntimeException(exception);
        }
    }

    /// Supplies an empty leaderboard for each missing difficulty.
    ///
    /// @param storedLeaderBoards the stored leader boards
    /// @return a leaderboard for every difficulty
    private static Map<Difficulty, LeaderBoard> normalizeLeaderBoards(
        final Map<Difficulty, LeaderBoard> storedLeaderBoards
    ) {
        final Map<Difficulty, LeaderBoard> normalized = new EnumMap<>(Difficulty.class);
        for (Difficulty value : Difficulty.values()) {
            final LeaderBoard stored = storedLeaderBoards == null ? null : storedLeaderBoards.get(value);
            normalized.put(value, Objects.requireNonNullElseGet(stored, () -> LeaderBoard.builder().build()));
        }
        return normalized;
    }

    /// Checks that a name is nonblank and at most 50 characters after trimming.
    ///
    /// @param name the player name
    /// @return `true` if the name meets the length and content requirements
    private static boolean isValidName(final String name) {
        return name != null && !name.isBlank() && name.trim().length() <= 50;
    }

    /// Checks for a case-insensitive match to a trimmed candidate name.
    ///
    /// @param playerDataMap the player data map
    /// @param candidate     the candidate player name to match
    /// @return `true` if a matching name exists
    private static boolean containsName(final Map<String, PlayerData> playerDataMap, final String candidate) {
        return candidate != null && playerDataMap.keySet()
            .stream()
            .anyMatch(name -> name.equalsIgnoreCase(candidate.trim()));
    }

    /// Returns the leaderboard for the active difficulty.
    ///
    /// @return the active difficulty's leaderboard
    public LeaderBoard leaderBoard() {
        return leaderBoard(difficulty);
    }

    /// Returns the leaderboard for a specific difficulty.
    ///
    /// @param difficulty the game difficulty
    /// @return the leaderboard for that difficulty
    public LeaderBoard leaderBoard(final Difficulty difficulty) {
        return leaderBoardByDifficulty.get(difficulty);
    }

    /// Returns a player's personal-best scores grouped by difficulty.
    ///
    /// @param playerName the stored player name
    /// @return the player's best-score map, or an empty optional if the profile is absent
    public Optional<PersonalBestByDifficulty> getPersonalBest(final String playerName) {
        return Optional.ofNullable(playerDataMap.get(playerName))
            .map(PlayerData::personalBestByDifficulty);
    }

    /// Returns a player's best score at a specific difficulty.
    ///
    /// @param difficulty the difficulty to look up
    /// @param playerName the stored player name
    /// @return the score, or an empty optional if the profile or score is absent
    public Optional<PlayerScore> getPersonalBest(final Difficulty difficulty, final String playerName) {
        return getPersonalBest(playerName)
            .map(personalBest -> personalBest.get(difficulty));
    }

    /// Returns the selected player name, or `null` when none is selected.
    ///
    /// @return the selected player name, or `null` when none is selected
    public String playerName() {
        return playerName;
    }

    /// Returns the names in the profile map's live key-set view.
    ///
    /// @return the stored player names
    public Set<String> playerNames() {
        return playerDataMap.keySet();
    }

    /// Finds the stored profile for an exact player name.
    ///
    /// @param playerName the player name
    /// @return the profile, or an empty optional if the name is not a key
    public Optional<PlayerData> playerData(final String playerName) {
        return Optional.ofNullable(playerDataMap.get(playerName));
    }

    /// Returns the number of games started by the named player.
    ///
    /// @param name the player name
    /// @return the recorded play count, or zero if the profile is absent
    public int playCount(final String name) {
        return playerData(name)
            .map(PlayerData::playCount)
            .orElse(0);
    }

    /// Returns the active difficulty.
    ///
    /// @return the active difficulty
    public Difficulty difficulty() {
        return difficulty;
    }

    /// Returns a player's saved difficulty, defaulting to normal for an unknown name.
    ///
    /// @param name the player name
    /// @return the player's saved difficulty, or normal if absent
    public Difficulty difficulty(final String name) {
        return playerData(name)
            .map(PlayerData::difficulty)
            .orElse(Difficulty.NORMAL);
    }

    /// Stores the active difficulty for the selected player and saves the data.
    ///
    /// @param difficulty the game difficulty
    public void setDifficulty(final Difficulty difficulty) {
        setDifficulty(playerName, difficulty);
    }

    /// Updates the active difficulty and stores it in the named profile when present.
    ///
    /// @param name       the player name
    /// @param difficulty the game difficulty
    public void setDifficulty(final String name, final Difficulty difficulty) {
        this.difficulty = Objects.requireNonNullElse(difficulty, Difficulty.NORMAL);
        playerData(name)
            .map(playerData -> playerData
                .toBuilder()
                .difficulty(difficulty)
                .build()
            )
            .ifPresent(playerData -> playerDataMap.put(name, playerData));
        save();
    }

    /// Increments an existing player's play count and records when the game started.
    ///
    /// @param name the player name
    public void recordPlay(final String name) {
        playerData(name)
            .map(playerData -> playerData
                .toBuilder()
                .playCount(1 + playerData.playCount())
                .lastPlayed(LocalDateTime.now())
                .build()
            )
            .ifPresent(playerData -> playerDataMap.put(name, playerData));
        save();
    }

    /// Adds a valid, unique player name and initializes its stored preferences.
    ///
    /// @param name the player name
    /// @return `true` if the name was valid and added
    public boolean addPlayerName(final String name) {
        if (!isValidName(name) || containsName(playerDataMap, name)) {
            return false;
        }
        playerDataMap.put(name.trim(), PlayerData
            .builder()
            .name(name)
            .build()
        );
        save();
        return true;
    }

    /// Selects a stored player and updates the active player name.
    ///
    /// @param name the player name
    /// @return `true` if the stored player was selected
    public boolean selectPlayerName(final String name) {
        final Optional<PlayerData> optPlayerData = playerData(name);
        if (optPlayerData.isEmpty()) {
            return false;
        }

        final PlayerData playerDataLocal = optPlayerData.get();
        playerName = playerDataLocal.name();
        difficulty = playerDataLocal.difficulty();

        save();
        return true;
    }

    /// Adds a score to the active difficulty's top ten and updates the selected player's best.
    ///
    /// @param playerScore the completed game score
    public void addPlayerScore(final PlayerScore playerScore) {
        leaderBoardByDifficulty.get(difficulty).addPlayerScore(playerScore);

        final var playerData = playerDataMap.get(playerName);
        if (playerData != null) {
            playerData.updatePersonalBest(playerScore);
        }
        save();
    }

    /// Writes the player data as JSON when a player is selected.
    private void save() {
        if (Objects.isNull(playerName)) {
            return;
        }

        final GameData stored = new GameData(
            playerName, leaderBoardByDifficulty, playerDataMap, difficulty
        );
        try {
            Files.createDirectories(file.getParent());
            OBJECT_MAPPER.writeValue(file.toFile(), stored);
        } catch (IOException exception) {
            // A score should never prevent the game-over screen from opening.
            throw new RuntimeException(exception);
        }
    }

}
