package me.tiaggy.braqit.infrastructure.messaging;

import me.tiaggy.braqit.domain.event.MatchScoreEvent;
import me.tiaggy.braqit.domain.model.Match;
import me.tiaggy.braqit.domain.model.Tournament;
import me.tiaggy.braqit.domain.model.enums.MatchStatus;
import me.tiaggy.braqit.domain.model.enums.TournamentStatus;
import me.tiaggy.braqit.domain.port.AuditLog;
import me.tiaggy.braqit.domain.port.EventBus;
import me.tiaggy.braqit.domain.port.MatchRepository;
import me.tiaggy.braqit.domain.port.TournamentRepository;
import me.tiaggy.braqit.domain.service.bracket.BracketEngine;

import java.util.List;

public class BracketAdvancer {

    private final TournamentRepository tournaments;
    private final MatchRepository matches;
    private final AuditLog audit;

    public BracketAdvancer(TournamentRepository tournaments, MatchRepository matches, AuditLog audit) {
        this.tournaments = tournaments;
        this.matches = matches;
        this.audit = audit;
    }

    public void register(EventBus bus) {
        bus.subscribe(MatchScoreEvent.class, this::onMatchScore);
    }

    void onMatchScore(MatchScoreEvent ev) {
        Tournament t = tournaments.findById(ev.tournamentId()).orElse(null);
        if (t == null) return;

        Match completed = matches.findById(ev.matchId()).orElse(null);
        if (completed == null) return;

        List<Match> existing = matches.findByTournament(t.getId());
        List<Match> follow = BracketEngine.of(t.getFormat()).onMatchCompleted(t.getId(), completed, existing);
        for (Match f : follow) matches.insert(f);

        boolean allDone = existing.stream().allMatch(x ->
                x.getStatus() == MatchStatus.COMPLETED || x.getStatus() == MatchStatus.BYE);
        if (allDone && follow.isEmpty() && t.getStatus() != TournamentStatus.FINISHED) {
            boolean flipped = tournaments.compareAndSetStatus(
                    t.getId(), t.getStatus(), TournamentStatus.FINISHED);
            if (flipped) {
                audit.record(ev.refereeUserId(), "FINISH", "Tournament", t.getId(), "Auto-finished after last match");
            }
        }
    }
}
