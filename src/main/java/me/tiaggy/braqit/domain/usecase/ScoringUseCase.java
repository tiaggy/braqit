package me.tiaggy.braqit.domain.usecase;

import me.tiaggy.braqit.domain.event.MatchScoreEvent;
import me.tiaggy.braqit.domain.model.Match;
import me.tiaggy.braqit.domain.model.User;
import me.tiaggy.braqit.domain.model.enums.MatchStatus;
import me.tiaggy.braqit.domain.model.enums.Role;
import me.tiaggy.braqit.domain.port.EventBus;
import me.tiaggy.braqit.domain.port.MatchRepository;
import me.tiaggy.braqit.domain.port.TournamentRefereeRepository;
import me.tiaggy.braqit.domain.validation.Validators;

import java.time.LocalDateTime;

public class ScoringUseCase {

    private final MatchRepository matches;
    private final TournamentRefereeRepository referees;
    private final EventBus events;

    public ScoringUseCase(MatchRepository matches, TournamentRefereeRepository referees, EventBus events) {
        this.matches = matches;
        this.referees = referees;
        this.events = events;
    }

    public Match recordScore(long matchId, String scoreText, Long winnerId, User caller) {
        if (caller == null) throw new IllegalArgumentException("Caller is required");
        if (!Validators.isScore(scoreText)) {
            throw new IllegalArgumentException("Invalid score format: " + scoreText);
        }
        Match m = matches.findById(matchId).orElseThrow(() -> new IllegalArgumentException("No match " + matchId));

        if (caller.getRole() == Role.REFEREE) {
            if (caller.getId() == null || !referees.isAssigned(m.getTournamentId(), caller.getId())) {
                throw new IllegalStateException("You are not assigned as a referee for this tournament");
            }
        } else if (caller.getRole() != Role.ORGANIZER) {
            throw new IllegalStateException("Only organizers and assigned referees can record scores");
        }

        if (m.getStatus() == MatchStatus.COMPLETED) {
            boolean isOrganizer = caller.getRole() == Role.ORGANIZER;
            boolean isOriginalReferee = caller.getRole() == Role.REFEREE
                    && caller.getId() != null
                    && caller.getId().equals(m.getRefereeUserId());
            if (!isOrganizer && !isOriginalReferee) {
                throw new IllegalStateException(
                        "Only an organizer or the referee who recorded this match may re-score it");
            }
        }

        String normalized = scoreText.trim();
        Long inferredWinner = inferWinner(normalized, m.getPlayer1Id(), m.getPlayer2Id());
        if (winnerId == null) winnerId = inferredWinner;
        if (winnerId != null && inferredWinner != null && !winnerId.equals(inferredWinner)) {
            throw new IllegalArgumentException("Winner does not match the score");
        }

        LocalDateTime playedAt = LocalDateTime.now();
        boolean ok = matches.tryRecordScore(matchId, normalized, winnerId, caller.getId(), playedAt);
        if (!ok) {
            throw new IllegalStateException("Match has already been scored by someone else");
        }
        m.setScoreText(normalized);
        m.setWinnerId(winnerId);
        m.setStatus(MatchStatus.COMPLETED);
        m.setPlayedAt(playedAt);
        m.setRefereeUserId(caller.getId());
        events.publish(new MatchScoreEvent(m.getId(), m.getTournamentId(), winnerId, normalized, caller.getId()));
        return m;
    }

    private Long inferWinner(String score, Long p1, Long p2) {
        String s = score.toLowerCase();
        if (s.equals("1-0")) return p1;
        if (s.equals("0-1")) return p2;
        if (s.equals("1/2-1/2") || s.equals("0.5-0.5") || s.equals("½-½")) return null;
        if (s.matches("^\\d+[:\\-]\\d+$")) {
            String[] parts = s.split("[:\\-]");
            int a = Integer.parseInt(parts[0]);
            int b = Integer.parseInt(parts[1]);
            if (a > b) return p1;
            if (b > a) return p2;
            return null;
        }
        return null;
    }
}
