package me.tiaggy.braqit.domain.port;

import java.util.List;

public interface TournamentRefereeRepository {
    void assign(long tournamentId, long userId);
    void unassign(long tournamentId, long userId);
    List<Long> findRefereeUserIds(long tournamentId);
    boolean isAssigned(long tournamentId, long userId);
}
