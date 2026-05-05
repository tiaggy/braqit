package me.tiaggy.braqit.domain.port;

import me.tiaggy.braqit.domain.model.MatchObjection;
import me.tiaggy.braqit.domain.model.enums.ObjectionStatus;

import java.util.List;
import java.util.Optional;

public interface ObjectionRepository {
    long insert(MatchObjection o);
    Optional<MatchObjection> findById(long id);
    Optional<MatchObjection> findByMatchAndPlayer(long matchId, long playerId);
    Optional<MatchObjection> findByMatch(long matchId);
    List<MatchObjection> findByTournament(long tournamentId);
    List<MatchObjection> findPendingByTournament(long tournamentId);
    void resolve(long objectionId, ObjectionStatus status, long resolvedByUserId, String note);
}
