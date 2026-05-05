package me.tiaggy.braqit.infrastructure.messaging;

import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import me.tiaggy.braqit.domain.event.DomainEvent;
import me.tiaggy.braqit.domain.port.EventBus;

import java.util.ArrayList;
import java.util.List;
import java.util.Map;
import java.util.concurrent.ConcurrentHashMap;
import java.util.function.Consumer;

public class InMemoryEventBus implements EventBus {

    private static final Logger log = LoggerFactory.getLogger(InMemoryEventBus.class);

    private final Map<Class<? extends DomainEvent>, List<Consumer<? extends DomainEvent>>> handlers = new ConcurrentHashMap<>();

    @Override
    @SuppressWarnings("unchecked")
    public <E extends DomainEvent> void publish(E event) {
        List<Consumer<? extends DomainEvent>> list = handlers.get(event.getClass());
        if (list == null) return;
        for (Consumer<? extends DomainEvent> raw : list) {
            try {
                ((Consumer<E>) raw).accept(event);
            } catch (Exception e) {
                log.error("Subscriber {} failed for event {}", raw, event, e);
            }
        }
    }

    @Override
    public synchronized <E extends DomainEvent> void subscribe(Class<E> type, Consumer<E> handler) {
        handlers.computeIfAbsent(type, k -> new ArrayList<>()).add(handler);
    }
}
