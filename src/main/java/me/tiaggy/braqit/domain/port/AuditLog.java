package me.tiaggy.braqit.domain.port;

import me.tiaggy.braqit.domain.model.AuditEntry;

import java.util.List;

public interface AuditLog {
    void record(Long userId, String action, String entity, Long entityId, String details);
    List<AuditEntry> findRecent(int limit);
}
