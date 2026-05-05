package me.tiaggy.braqit.domain.model;

import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Data;
import lombok.NoArgsConstructor;
import me.tiaggy.braqit.domain.model.enums.Format;
import me.tiaggy.braqit.domain.model.enums.Sport;
import me.tiaggy.braqit.domain.model.enums.TournamentStatus;

import java.time.LocalDate;

@Data
@Builder
@NoArgsConstructor
@AllArgsConstructor
public class Tournament {
    private Long id;
    private String name;
    private Sport sport;
    private Format format;
    private LocalDate startDate;
    private LocalDate endDate;
    private String location;
    private TournamentStatus status;
    private Long organizerUserId;
}
