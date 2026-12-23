package com.alienforce.leaderboard;

import com.alienforce.game.Difficulty;
import com.fasterxml.jackson.annotation.JsonIgnore;
import com.fasterxml.jackson.annotation.JsonInclude;
import com.fasterxml.jackson.databind.ObjectMapper;
import com.fasterxml.jackson.databind.SerializationFeature;
import com.fasterxml.jackson.datatype.jsr310.JavaTimeModule;
import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.Objects;

/// Persists the player name and the ten most recent game scores as JSON.
public final class LeaderboardStore {

    private static final int MAX_RECORDS = 10;
    private static final ObjectMapper OBJECT_MAPPER = new ObjectMapper()
        .registerModule(new JavaTimeModule())
        .disable(SerializationFeature.WRITE_DATES_AS_TIMESTAMPS)
        .enable(SerializationFeature.INDENT_OUTPUT);

    @JsonIgnore
    private final Path file;
    private final List<String> playerNames;
    private final LeaderBoard leaderBoard;
    private final Map<String, Integer> playCounts;
    private String playerName;
    private Difficulty difficulty;

    private LeaderboardStore(
        final Path file,
        final String playerName,
        final List<String> playerNames,
        final LeaderBoard leaderBoard,
        final Map<String, Integer> playCounts,
        final Difficulty difficulty
    ) {
        this.file = file;
        this.playerName = playerName;
        this.playerNames = playerNames;
        this.leaderBoard = leaderBoard;
        this.playCounts = playCounts;
        this.difficulty = Objects.requireNonNullElse(difficulty, Difficulty.NORMAL);
    }

    public static LeaderboardStore load() {
        final Path file = Path.of(
            System.getProperty("user.home", "."),
            ".alien-force",
            ".alien-force-leaderboard.json"
        );
        if (!Files.exists(file)) {
            return new LeaderboardStore(
                file, null, new ArrayList<>(), LeaderBoard.builder().build(), new LinkedHashMap<>(), Difficulty.NORMAL
            );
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
            return new LeaderboardStore(
                file,
                selectedName,
                playerNames,
                stored.leaderBoard(),
                normalizePlayCounts(playerNames, stored.playCounts()),
                stored.difficulty()
            );
        } catch (IOException | RuntimeException exception) {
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
        return leaderBoard;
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

    public void setDifficulty(final Difficulty difficulty) {
        this.difficulty = Objects.requireNonNullElse(difficulty, Difficulty.NORMAL);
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
        save();
        return true;
    }

    public boolean selectPlayerName(final String name) {
        final String storedName = findName(playerNames, name);
        if (storedName == null) {
            return false;
        }
        playerName = storedName;
        save();
        return true;
    }

    public void record(final String name, final int level, final int score) {
        leaderBoard.addPlayerScore(
            PlayerScore
                .builder()
                .name(name)
                .level(level)
                .score(score)
                .build()
        );
        save();
    }

    private void save() {
        if (Objects.isNull(playerName)) {
            return;
        }

        final StoredLeaderboard stored = new StoredLeaderboard(
            playerName, playerNames, leaderBoard, playCounts, difficulty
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
        LeaderBoard leaderBoard,
        Map<String, Integer> playCounts,
        Difficulty difficulty
    ) {

    }
}
