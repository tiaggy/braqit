package me.tiaggy.braqit.domain.event;

import me.tiaggy.braqit.domain.model.enums.ObjectionStatus;

import java.time.Instant;

public record ObjectionEvent(
        long objectionId,
        long matchId,
        long playerId,
        ObjectionStatus status,
        Long actorUserId,
        String details,
        Instant occurredAt
) implements DomainEvent {

    public ObjectionEvent(long objectionId, long matchId, long playerId,
                          ObjectionStatus status, Long actorUserId, String details) {
        this(objectionId, matchId, playerId, status, actorUserId, details, Instant.now());
    }
}
