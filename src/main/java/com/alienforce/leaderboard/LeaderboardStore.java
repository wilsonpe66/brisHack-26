package com.alienforce.leaderboard;

import com.alienforce.game.Difficulty;
import com.fasterxml.jackson.annotation.JsonIgnore;
import com.fasterxml.jackson.annotation.JsonInclude;
import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.ArrayList;
import java.util.EnumMap;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.Map.Entry;
import java.util.Objects;
import java.util.Optional;
import java.util.function.Function;
import java.util.stream.Collectors;
import java.util.stream.Stream;
import lombok.Builder;
import tools.jackson.databind.ObjectMapper;
import tools.jackson.databind.SerializationFeature;
import tools.jackson.databind.cfg.DateTimeFeature;
import tools.jackson.databind.json.JsonMapper;

/// Persists the player name and the ten most recent game scores as JSON.
@Builder(toBuilder = true)
public final class LeaderboardStore {

    private static final int MAX_RECORDS = 10;
    private static final ObjectMapper OBJECT_MAPPER = JsonMapper
        .builder()
        .disable(DateTimeFeature.WRITE_DATES_AS_TIMESTAMPS)
        .enable(SerializationFeature.INDENT_OUTPUT)
        .build();

    @JsonIgnore
    private final Path file;
    private final List<String> playerNames;
    private final Map<Difficulty, LeaderBoard> leaderBoardByDifficulty;
    private final Map<String, Integer> playCounts;
    private final Map<String, Difficulty> playerDifficulties;
    private String playerName;
    private Difficulty difficulty;

    /// Creates a `LeaderboardStore` with the supplied configuration.
    ///
    /// @param file                    the JSON storage path
    /// @param playerNames             the player names
    /// @param leaderBoardByDifficulty the leader board by difficulty
    /// @param playCounts              the play counts
    /// @param playerDifficulties      the player difficulties
    /// @param playerName              the player name
    /// @param difficulty              the game difficulty
    private LeaderboardStore(
        final Path file,
        final List<String> playerNames,
        final Map<Difficulty, LeaderBoard> leaderBoardByDifficulty,
        final Map<String, Integer> playCounts,
        final Map<String, Difficulty> playerDifficulties,
        final String playerName,
        final Difficulty difficulty
    ) {
        this.file = file;
        this.playerName = playerName;
        this.playCounts = playCounts;
        this.playerDifficulties = playerDifficulties;
        this.difficulty = Objects.requireNonNullElse(difficulty, Difficulty.NORMAL);
        this.playerNames = playerNames;
        this.leaderBoardByDifficulty = leaderBoardByDifficulty;
    }

    /// Loads stored player data, or creates an empty store when the file is absent.
    ///
    /// @return the loaded or newly initialized store
    public static LeaderboardStore load() {
        final Path file = Path.of(
            System.getProperty("user.home", "."),
            ".alien-force",
            ".alien-force-leaderboard.json"
        );
        if (!Files.exists(file)) {
            final Map<Difficulty, LeaderBoard> leaderBoardByDifficulty = Stream.of(Difficulty.values())
                .collect(Collectors.toMap(Function.identity(), _ -> LeaderBoard.builder().build()));
            return LeaderboardStore
                .builder()
                .file(file)
                .playerNames(new ArrayList<>())
                .leaderBoardByDifficulty(leaderBoardByDifficulty)
                .playCounts(new LinkedHashMap<>())
                .playerDifficulties(new LinkedHashMap<>())
                .difficulty(Difficulty.NORMAL)
                .build();
        }

        try {
            final StoredLeaderboard stored = OBJECT_MAPPER.readValue(file.toFile(), StoredLeaderboard.class);
            final List<String> playerNames = normalizeNames(stored.playerNames());
            final String playerName = stored.playerName();
            if (isValidName(playerName) && !containsName(playerNames, playerName)) {
                final String trimmedPlayerName = playerName.trim();
                playerNames.add(trimmedPlayerName);
            }
            final String selectedName = findName(playerNames, playerName);
            final Difficulty legacyDifficulty = Objects.requireNonNullElse(stored.difficulty(), Difficulty.NORMAL);
            final Map<String, Difficulty> playerDifficulties = normalizePlayerDifficulties(
                playerNames, stored.playerDifficulties(), legacyDifficulty
            );
            return LeaderboardStore
                .builder()
                .file(file)
                .playerName(selectedName)
                .playerNames(playerNames)
                .leaderBoardByDifficulty(normalizeLeaderBoards(stored.leaderBoardByDifficulty()))
                .playCounts(normalizePlayCounts(playerNames, stored.playCounts()))
                .playerDifficulties(playerDifficulties)
                .difficulty(selectedName == null
                    ? legacyDifficulty
                    : playerDifficulties.getOrDefault(selectedName, legacyDifficulty))
                .build();
        } catch (RuntimeException exception) {
            throw new RuntimeException(exception);
        }
    }

    /// Keeps at most ten scores, ordered by descending score and then date.
    ///
    /// @param scores the scores
    /// @return keeps at most ten scores, ordered by descending score and then date
    private static List<PlayerScore> retainRecentScores(final List<PlayerScore> scores) {
        return scores
            .stream()
            .sorted(LeaderBoard.comparator)
            .limit(MAX_RECORDS)
            .toList();
    }

    /// Trims valid player names and removes case-insensitive duplicates.
    ///
    /// @param names the player names
    /// @return the valid, trimmed, unique names
    private static List<String> normalizeNames(final List<String> names) {
        final List<String> normalized = new ArrayList<>();
        if (names != null) {
            names.stream()
                .filter(LeaderboardStore::isValidName)
                .map(String::trim)
                .filter(name -> !containsName(normalized, name))
                .forEach(normalized::add);
        }
        return normalized;
    }

    /// Matches stored play counts to player names and clamps counts to zero or greater.
    ///
    /// @param names        the player names
    /// @param storedCounts the stored counts
    /// @return the normalized play counts keyed by stored player name
    private static Map<String, Integer> normalizePlayCounts(final List<String> names, final Map<String, Integer> storedCounts) {
        final Map<String, Integer> normalized = new LinkedHashMap<>();
        names.forEach(name -> {
            final int count = storedCounts == null ? 0 : storedCounts.entrySet()
                .stream()
                .filter(entry -> entry.getKey().equalsIgnoreCase(name))
                .map(Map.Entry::getValue)
                .filter(Objects::nonNull)
                .findFirst()
                .orElse(0);
            normalized.put(name, Math.max(0, count));
        });
        return normalized;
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

    /// Matches player difficulties by name and supplies missing defaults.
    ///
    /// @param names              the player names
    /// @param storedDifficulties the stored difficulties
    /// @param fallback           the fallback
    /// @return the difficulty for every stored player
    private static Map<String, Difficulty> normalizePlayerDifficulties(
        final List<String> names,
        final Map<String, Difficulty> storedDifficulties,
        final Difficulty fallback
    ) {
        final Map<String, Difficulty> normalized = new LinkedHashMap<>();
        names.forEach(name -> {
            final Difficulty stored = storedDifficulties == null ? null : storedDifficulties.entrySet()
                .stream()
                .filter(entry -> entry.getKey().equalsIgnoreCase(name))
                .map(Map.Entry::getValue)
                .filter(Objects::nonNull)
                .findFirst()
                .orElse(null);
            normalized.put(name, Objects.requireNonNullElse(stored, fallback));
        });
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
    /// @param names     the player names
    /// @param candidate the candidate player name to match
    /// @return `true` if a matching name exists
    private static boolean containsName(final List<String> names, final String candidate) {
        return candidate != null && names.stream().anyMatch(name -> name.equalsIgnoreCase(candidate.trim()));
    }

    /// Returns the stored spelling of a matching name, or `null` when absent.
    ///
    /// @param names     the player names
    /// @param candidate the candidate player name to match
    /// @return the stored spelling of a matching name, or `null` when absent
    private static String findName(final List<String> names, final String candidate) {
        if (candidate == null) {
            return null;
        }
        return names
            .stream()
            .filter(name -> name.equalsIgnoreCase(candidate.trim()))
            .findFirst()
            .orElse(null);
    }

    /// Returns the leaderboard for the requested or currently selected difficulty.
    ///
    /// @return the leaderboard for the requested or currently selected difficulty
    public LeaderBoard leaderBoard() {
        return leaderBoard(difficulty);
    }

    /// Returns the leaderboard for the requested or currently selected difficulty.
    ///
    /// @param difficulty the game difficulty
    /// @return the leaderboard for the requested or currently selected difficulty
    public LeaderBoard leaderBoard(final Difficulty difficulty) {
        return leaderBoardByDifficulty.get(difficulty);
    }

    public Map<Difficulty, PlayerScore> getPersonalBest(final String playerName) {
        return leaderBoardByDifficulty
            .values()
            .stream()
            .map(LeaderBoard::getPersonalBest)
            .map(map -> map.get(playerName))
            .filter(Objects::nonNull)
            .collect(Collectors.toUnmodifiableMap(PlayerScore::difficulty, id -> id));
    }

    public Optional<PlayerScore> getPersonalBest(final Difficulty difficulty, final String playerName) {
        return Optional.ofNullable(leaderBoardByDifficulty.get(difficulty))
            .map(LeaderBoard::getPersonalBest)
            .map(s -> s.get(playerName));
    }

    /// Returns the selected player name, or `null` when none is selected.
    ///
    /// @return the selected player name, or `null` when none is selected
    public String playerName() {
        return playerName;
    }

    /// Returns an immutable copy of the stored player names.
    ///
    /// @return an immutable copy of the stored player names
    public List<String> playerNames() {
        return List.copyOf(playerNames);
    }

    /// Returns the player play count, matching the name without regard to case.
    ///
    /// @param name the player name
    /// @return the player play count, matching the name without regard to case
    public int playCount(final String name) {
        return playCounts.entrySet().stream()
            .filter(entry -> entry.getKey().equalsIgnoreCase(name))
            .map(Map.Entry::getValue)
            .findFirst()
            .orElse(0);
    }

    /// Returns the selected difficulty or the named player difficulty.
    ///
    /// @return the selected difficulty or the named player difficulty
    public Difficulty difficulty() {
        return difficulty;
    }

    /// Returns the selected difficulty or the named player difficulty.
    ///
    /// @param name the player name
    /// @return the selected difficulty or the named player difficulty
    public Difficulty difficulty(final String name) {
        final String storedName = findName(playerNames, name);
        return storedName == null
            ? Difficulty.NORMAL
            : playerDifficulties.getOrDefault(storedName, Difficulty.NORMAL);
    }

    /// Stores the selected difficulty for an existing player and saves the data.
    ///
    /// @param difficulty the game difficulty
    public void setDifficulty(final Difficulty difficulty) {
        setDifficulty(playerName, difficulty);
    }

    /// Stores the selected difficulty for an existing player and saves the data.
    ///
    /// @param name       the player name
    /// @param difficulty the game difficulty
    public void setDifficulty(final String name, final Difficulty difficulty) {
        final String storedName = findName(playerNames, name);
        if (storedName == null) {
            return;
        }
        this.difficulty = Objects.requireNonNullElse(difficulty, Difficulty.NORMAL);
        playerDifficulties.put(storedName, this.difficulty);
        save();
    }

    /// Increments the play count for an existing player and saves the data.
    ///
    /// @param name the player name
    public void recordPlay(final String name) {
        final String storedName = findName(playerNames, name);
        if (storedName == null) {
            return;
        }
        playCounts.merge(storedName, 1, Integer::sum);
        save();
    }

    /// Adds a valid, unique player name and initializes its stored preferences.
    ///
    /// @param name the player name
    /// @return `true` if the name was valid and added
    public boolean addPlayerName(final String name) {
        if (!isValidName(name) || containsName(playerNames, name)) {
            return false;
        }
        playerNames.add(name.trim());
        playCounts.put(name.trim(), 0);
        playerDifficulties.put(name.trim(), Difficulty.NORMAL);
        save();
        return true;
    }

    /// Selects a stored player and updates the active player name.
    ///
    /// @param name the player name
    /// @return `true` if the stored player was selected
    public boolean selectPlayerName(final String name) {
        final String storedName = findName(playerNames, name);
        if (storedName == null) {
            return false;
        }
        playerName = storedName;
        difficulty = difficulty(storedName);
        save();
        return true;
    }

    /// Adds a completed score and updates the personal best when improved.
    ///
    /// @param playerScore the completed game score
    public void addPlayerScore(final PlayerScore playerScore) {
        leaderBoardByDifficulty.get(difficulty).addPlayerScore(playerScore);
        save();
    }

    /// Writes the player data as JSON when a player is selected.
    private void save() {
        if (Objects.isNull(playerName)) {
            return;
        }

        final StoredLeaderboard stored = new StoredLeaderboard(
            playerName, playerNames, leaderBoardByDifficulty, playCounts, playerDifficulties, difficulty
        );
        try {
            Files.createDirectories(file.getParent());
            OBJECT_MAPPER.writeValue(file.toFile(), stored);
        } catch (IOException exception) {
            // A score should never prevent the game-over screen from opening.
            throw new RuntimeException(exception);
        }
    }

    /// Creates a `StoredLeaderboard` with the supplied configuration.
    ///
    /// @param playerName              the player name
    /// @param playerNames             the player names
    /// @param leaderBoardByDifficulty the leader board by difficulty
    /// @param playCounts              the play counts
    /// @param playerDifficulties      the player difficulties
    /// @param difficulty              the game difficulty Defines the JSON representation of player and leaderboard data.
    /// @param playerName              the player name
    /// @param playerNames             the player names
    /// @param leaderBoardByDifficulty the leader board by difficulty
    /// @param playCounts              the play counts
    /// @param playerDifficulties      the player difficulties
    /// @param difficulty              the game difficulty
    @JsonInclude(JsonInclude.Include.ALWAYS)
    private record StoredLeaderboard(
        String playerName,
        List<String> playerNames,
        Map<Difficulty, LeaderBoard> leaderBoardByDifficulty,
        Map<String, Integer> playCounts,
        Map<String, Difficulty> playerDifficulties,
        Difficulty difficulty
    ) {

    }
}
