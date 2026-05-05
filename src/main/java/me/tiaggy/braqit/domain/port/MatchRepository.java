package me.tiaggy.braqit.domain.port;

import me.tiaggy.braqit.domain.model.Match;

import java.time.LocalDateTime;
import java.util.List;
import java.util.Optional;

public interface MatchRepository {
    List<Match> findByTournament(long tournamentId);
    Optional<Match> findById(long id);
    List<Match> findByPlayer(long playerId);
    long insert(Match m);
    void update(Match m);
    void deleteByTournamentNonCompleted(long tournamentId);

    boolean tryRecordScore(long matchId, String scoreText, Long winnerId,
                           Long refereeUserId, LocalDateTime playedAt);
}
