package me.tiaggy.braqit.domain.port;

import me.tiaggy.braqit.domain.event.DomainEvent;

import java.util.function.Consumer;

public interface EventBus {
    <E extends DomainEvent> void publish(E event);

    <E extends DomainEvent> void subscribe(Class<E> type, Consumer<E> handler);
}
