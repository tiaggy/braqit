package me.tiaggy.braqit.domain.model;

import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Data;
import lombok.NoArgsConstructor;
import me.tiaggy.braqit.domain.model.enums.ObjectionStatus;

import java.time.LocalDateTime;

@Data
@Builder
@NoArgsConstructor
@AllArgsConstructor
public class MatchObjection {
    private Long id;
    private Long matchId;
    private Long playerId;
    private String reason;
    private ObjectionStatus status;
    private LocalDateTime createdAt;
    private LocalDateTime resolvedAt;
    private Long resolvedByUserId;
    private String resolutionNote;
}
