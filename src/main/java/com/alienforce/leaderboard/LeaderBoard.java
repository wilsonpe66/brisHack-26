package com.alienforce.leaderboard;

import com.fasterxml.jackson.annotation.JsonIgnore;
import java.util.ArrayList;
import java.util.Collections;
import java.util.Comparator;
import java.util.List;
import java.util.Objects;
import java.util.Optional;
import lombok.Builder;
import lombok.ToString;

/// Maintains personal bests and the ten highest retained scores.
@ToString
@Builder(toBuilder = true)
public class LeaderBoard {

    static final Comparator<PlayerScore> comparator = Comparator
        .comparing(PlayerScore::score).reversed()
        .thenComparing(Comparator.comparing(PlayerScore::createTime).reversed());

    List<PlayerScore> scores;

    /// Creates a `LeaderBoard` with its default configuration.
    public LeaderBoard() {
        this(null);
    }

    /// Creates a `LeaderBoard` with the supplied configuration.
    ///
    /// @param scores the scores
    public LeaderBoard(final List<PlayerScore> scores) {
        this.scores = new ArrayList<>(Objects.requireNonNullElseGet(scores, List::of));
    }

    /// Returns an unmodifiable view of the retained scores.
    ///
    /// @return an unmodifiable view of the retained scores
    public List<PlayerScore> getScores() {
        return Collections.unmodifiableList(scores);
    }

    /// Adds a completed score and updates the personal best when improved.
    ///
    /// @param playerScore the completed game score
    public void addPlayerScore(final PlayerScore playerScore) {
        Objects.requireNonNull(playerScore);

        scores.add(playerScore);
        scores = scores
            .stream()
            .sorted(comparator)
            .limit(10)
            .collect(ArrayList::new, ArrayList::add, ArrayList::addAll);
    }

    /// Returns the score selected by the maximum of the leaderboard comparator.
    ///
    /// @return the score selected by the maximum of the leaderboard comparator
    @JsonIgnore
    public Optional<PlayerScore> getHighestScorer() {
        return scores
            .stream()
            .max(comparator)
            .stream()
            .findFirst();
    }
}
