package me.tiaggy.braqit.domain.event;

import java.time.Instant;

public record MatchScoreEvent(
        long matchId,
        long tournamentId,
        Long winnerId,
        String scoreText,
        Long refereeUserId,
        Instant occurredAt
) implements DomainEvent {
    public MatchScoreEvent(long matchId, long tournamentId, Long winnerId, String scoreText, Long refereeUserId) {
        this(matchId, tournamentId, winnerId, scoreText, refereeUserId, Instant.now());
    }
}
