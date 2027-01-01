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

/// Maintains the ten highest scores for one difficulty.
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

    /// Adds a score, sorts by descending score and timestamp, and retains ten entries.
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

    /// Returns the last entry under the descending score comparator.
    ///
    /// @return the last ranked score, or an empty optional when there are no scores
    @JsonIgnore
    public Optional<PlayerScore> getHighestScorer() {
        return scores
            .stream()
            .max(comparator)
            .stream()
            .findFirst();
    }
}
