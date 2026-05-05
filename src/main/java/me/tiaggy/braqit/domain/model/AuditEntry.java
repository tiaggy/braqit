package me.tiaggy.braqit.domain.model;

import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Data;
import lombok.NoArgsConstructor;

import java.time.LocalDateTime;

@Data
@Builder
@NoArgsConstructor
@AllArgsConstructor
public class AuditEntry {
    private Long id;
    private LocalDateTime timestamp;
    private Long userId;
    private String username;
    private String action;
    private String entity;
    private Long entityId;
    private String details;
}
