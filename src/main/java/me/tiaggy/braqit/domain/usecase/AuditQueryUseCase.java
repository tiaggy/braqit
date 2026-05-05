package me.tiaggy.braqit.domain.usecase;

import me.tiaggy.braqit.domain.model.AuditEntry;
import me.tiaggy.braqit.domain.port.AuditLog;

import java.util.List;

public class AuditQueryUseCase {

    private final AuditLog auditLog;

    public AuditQueryUseCase(AuditLog auditLog) {
        this.auditLog = auditLog;
    }

    public List<AuditEntry> findRecent(int limit) {
        return auditLog.findRecent(limit);
    }
}
