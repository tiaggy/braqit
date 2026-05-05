package me.tiaggy.braqit.domain.model;

import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Data;
import lombok.NoArgsConstructor;
import me.tiaggy.braqit.domain.model.enums.MatchStatus;

import java.time.LocalDateTime;

@Data
@Builder
@NoArgsConstructor
@AllArgsConstructor
public class Match {
    private Long id;
    private Long tournamentId;
    private Integer roundNumber;
    private Integer matchOrder;
    private Long player1Id;
    private Long player2Id;
    private Long winnerId;
    private String scoreText;
    private LocalDateTime playedAt;
    private Long refereeUserId;
    private MatchStatus status;
}
