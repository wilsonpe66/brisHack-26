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
import java.util.Objects;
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

    private static List<PlayerScore> retainRecentScores(final List<PlayerScore> scores) {
        return scores
            .stream()
            .sorted(LeaderBoard.comparator)
            .limit(MAX_RECORDS)
            .toList();
    }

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

    private static boolean isValidName(final String name) {
        return name != null && !name.isBlank() && name.trim().length() <= 50;
    }

    private static boolean containsName(final List<String> names, final String candidate) {
        return candidate != null && names.stream().anyMatch(name -> name.equalsIgnoreCase(candidate.trim()));
    }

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

    public LeaderBoard leaderBoard() {
        return leaderBoard(difficulty);
    }

    public LeaderBoard leaderBoard(final Difficulty difficulty) {
        return leaderBoardByDifficulty.get(difficulty);
    }

    public String playerName() {
        return playerName;
    }

    public List<String> playerNames() {
        return List.copyOf(playerNames);
    }

    public int playCount(final String name) {
        return playCounts.entrySet().stream()
            .filter(entry -> entry.getKey().equalsIgnoreCase(name))
            .map(Map.Entry::getValue)
            .findFirst()
            .orElse(0);
    }

    public Difficulty difficulty() {
        return difficulty;
    }

    public Difficulty difficulty(final String name) {
        final String storedName = findName(playerNames, name);
        return storedName == null
            ? Difficulty.NORMAL
            : playerDifficulties.getOrDefault(storedName, Difficulty.NORMAL);
    }

    public void setDifficulty(final Difficulty difficulty) {
        setDifficulty(playerName, difficulty);
    }

    public void setDifficulty(final String name, final Difficulty difficulty) {
        final String storedName = findName(playerNames, name);
        if (storedName == null) {
            return;
        }
        this.difficulty = Objects.requireNonNullElse(difficulty, Difficulty.NORMAL);
        playerDifficulties.put(storedName, this.difficulty);
        save();
    }

    public void recordPlay(final String name) {
        final String storedName = findName(playerNames, name);
        if (storedName == null) {
            return;
        }
        playCounts.merge(storedName, 1, Integer::sum);
        save();
    }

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

    public void addPlayerScore(final PlayerScore playerScore) {
        leaderBoardByDifficulty.get(difficulty).addPlayerScore(playerScore);
        save();
    }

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
