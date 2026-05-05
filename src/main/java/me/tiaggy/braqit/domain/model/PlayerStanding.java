package me.tiaggy.braqit.domain.model;

import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Data;
import lombok.NoArgsConstructor;

@Data
@Builder
@NoArgsConstructor
@AllArgsConstructor
public class PlayerStanding {
    private Long playerId;
    private String playerName;
    private int played;
    private int won;
    private int drawn;
    private int lost;
    private double points;
}
