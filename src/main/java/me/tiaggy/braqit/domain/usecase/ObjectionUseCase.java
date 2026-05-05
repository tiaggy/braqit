package me.tiaggy.braqit.domain.usecase;

import me.tiaggy.braqit.domain.event.ObjectionEvent;
import me.tiaggy.braqit.domain.model.Match;
import me.tiaggy.braqit.domain.model.MatchObjection;
import me.tiaggy.braqit.domain.model.enums.MatchStatus;
import me.tiaggy.braqit.domain.model.enums.ObjectionStatus;
import me.tiaggy.braqit.domain.port.EventBus;
import me.tiaggy.braqit.domain.port.MatchRepository;
import me.tiaggy.braqit.domain.port.ObjectionRepository;

import java.time.LocalDateTime;
import java.util.Comparator;
import java.util.List;
import java.util.Optional;

public class ObjectionUseCase {

    private final ObjectionRepository objections;
    private final MatchRepository matches;
    private final EventBus events;

    public ObjectionUseCase(ObjectionRepository objections, MatchRepository matches, EventBus events) {
        this.objections = objections;
        this.matches = matches;
        this.events = events;
    }

    public Optional<MatchObjection> findByMatch(long matchId)         { return objections.findByMatch(matchId); }
    public List<MatchObjection> findByTournament(long tournamentId)   { return objections.findByTournament(tournamentId); }
    public List<MatchObjection> findPending(long tournamentId)        { return objections.findPendingByTournament(tournamentId); }

    public boolean canObject(long matchId, long playerId) {
        Match m = matches.findById(matchId).orElse(null);
        if (m == null || m.getStatus() != MatchStatus.COMPLETED) return false;
        if (!playerInMatch(m, playerId)) return false;
        if (objections.findByMatchAndPlayer(matchId, playerId).isPresent()) return false;
        return isLastCompletedMatch(playerId, m);
    }

    public MatchObjection submit(long matchId, long playerId, String reason) {
        Match m = matches.findById(matchId).orElseThrow(() -> new IllegalArgumentException("No match " + matchId));
        if (m.getStatus() != MatchStatus.COMPLETED)
            throw new IllegalStateException("Only completed matches can be objected");
        if (!playerInMatch(m, playerId))
            throw new IllegalStateException("Player did not participate in this match");
        if (objections.findByMatchAndPlayer(matchId, playerId).isPresent())
            throw new IllegalStateException("This player has already objected this match");
        if (!isLastCompletedMatch(playerId, m))
            throw new IllegalStateException("Only the player's last played match can be objected");

        String trimmedReason = reason == null ? "" : reason.trim();
        MatchObjection o = MatchObjection.builder()
                .matchId(matchId)
                .playerId(playerId)
                .reason(trimmedReason)
                .status(ObjectionStatus.PENDING)
                .createdAt(LocalDateTime.now())
                .build();
        long id = objections.insert(o);
        o.setId(id);
        events.publish(new ObjectionEvent(id, matchId, playerId,
                ObjectionStatus.PENDING, null,
                "player " + playerId + " objected: " + trimmedReason));
        return o;
    }

    public void resolve(long objectionId, boolean accept, long organizerUserId, String note) {
        ObjectionStatus newStatus = accept ? ObjectionStatus.ACCEPTED : ObjectionStatus.REJECTED;
        MatchObjection o = objections.findById(objectionId)
                .orElseThrow(() -> new IllegalArgumentException("No objection " + objectionId));
        objections.resolve(objectionId, newStatus, organizerUserId, note);
        events.publish(new ObjectionEvent(objectionId, o.getMatchId(), o.getPlayerId(),
                newStatus, organizerUserId, note));
    }

    private boolean playerInMatch(Match m, long playerId) {
        Long p1 = m.getPlayer1Id();
        Long p2 = m.getPlayer2Id();
        return (p1 != null && p1 == playerId) || (p2 != null && p2 == playerId);
    }

    private boolean isLastCompletedMatch(long playerId, Match candidate) {
        List<Match> completed = matches.findByPlayer(playerId);
        if (completed.isEmpty()) return false;
        Match last = completed.stream()
                .max(Comparator.comparing(Match::getPlayedAt,
                        Comparator.nullsFirst(Comparator.naturalOrder())))
                .orElse(null);
        return last != null && last.getId().equals(candidate.getId());
    }
}
