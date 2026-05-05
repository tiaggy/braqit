package me.tiaggy.braqit.domain.event;

import java.time.Instant;

public interface DomainEvent {
    Instant occurredAt();
}
