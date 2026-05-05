package me.tiaggy.braqit.infrastructure.messaging;

import me.tiaggy.braqit.domain.event.MatchScoreEvent;
import me.tiaggy.braqit.domain.event.ObjectionEvent;
import me.tiaggy.braqit.domain.model.enums.ObjectionStatus;
import me.tiaggy.braqit.domain.port.AuditLog;
import me.tiaggy.braqit.domain.port.EventBus;

public class AuditEventLogger {

    private final AuditLog audit;

    public AuditEventLogger(AuditLog audit) {
        this.audit = audit;
    }

    public void register(EventBus bus) {
        bus.subscribe(MatchScoreEvent.class, this::onMatchScore);
        bus.subscribe(ObjectionEvent.class,  this::onObjection);
    }

    void onMatchScore(MatchScoreEvent ev) {
        String details = ev.scoreText() + " winner=" + ev.winnerId();
        audit.record(ev.refereeUserId(), "SCORE", "Match", ev.matchId(), details);
    }

    void onObjection(ObjectionEvent ev) {
        String action = ev.status() == ObjectionStatus.PENDING
                ? "OBJECTION"
                : "OBJECTION_" + ev.status().name();
        audit.record(ev.actorUserId(), action, "Match", ev.matchId(), ev.details());
    }
}
