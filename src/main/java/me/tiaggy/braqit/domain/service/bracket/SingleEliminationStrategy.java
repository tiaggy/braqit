package me.tiaggy.braqit.domain.service.bracket;

import me.tiaggy.braqit.domain.model.Match;
import me.tiaggy.braqit.domain.model.Player;
import me.tiaggy.braqit.domain.model.enums.MatchStatus;

import java.util.ArrayList;
import java.util.Comparator;
import java.util.List;

public class SingleEliminationStrategy implements BracketStrategy {

    @Override
    public List<Match> generate(long tournamentId, List<Player> seededPlayers) {
        if (seededPlayers.size() < 2)
            throw new IllegalArgumentException("Need at least 2 players");

        int bracketSize = nextPowerOfTwo(seededPlayers.size());
        int byes = bracketSize - seededPlayers.size();

        List<Player> padded = new ArrayList<>(seededPlayers);
        for (int i = 0; i < byes; i++) padded.add(null);

        int[] order = bracketOrder(bracketSize);

        List<Match> firstRound = new ArrayList<>();
        for (int i = 0; i < bracketSize / 2; i++) {
            Player p1 = padded.get(order[i * 2] - 1);
            Player p2 = padded.get(order[i * 2 + 1] - 1);
            Match.MatchBuilder b = Match.builder()
                    .tournamentId(tournamentId)
                    .roundNumber(1)
                    .matchOrder(i + 1)
                    .player1Id(p1 == null ? null : p1.getId())
                    .player2Id(p2 == null ? null : p2.getId());
            if (p1 == null && p2 != null) {
                b.status(MatchStatus.BYE).winnerId(p2.getId()).scoreText("BYE");
            } else if (p2 == null && p1 != null) {
                b.status(MatchStatus.BYE).winnerId(p1.getId()).scoreText("BYE");
            } else {
                b.status(MatchStatus.SCHEDULED);
            }
            firstRound.add(b.build());
        }
        return firstRound;
    }

    @Override
    public List<Match> onMatchCompleted(long tournamentId, Match completed, List<Match> existing) {
        int round = completed.getRoundNumber();
        int order = completed.getMatchOrder();
        int siblingOrder = (order % 2 == 1) ? order + 1 : order - 1;

        Match sibling = existing.stream()
                .filter(m -> m.getRoundNumber() == round && m.getMatchOrder() == siblingOrder)
                .findFirst()
                .orElse(null);

        if (sibling == null) return List.of();
        if (sibling.getStatus() != MatchStatus.COMPLETED && sibling.getStatus() != MatchStatus.BYE) return List.of();

        int nextOrder = (Math.min(order, siblingOrder) + 1) / 2;
        int nextRound = round + 1;

        boolean alreadyExists = existing.stream()
                .anyMatch(m -> m.getRoundNumber() == nextRound && m.getMatchOrder() == nextOrder);
        if (alreadyExists) return List.of();

        Long w1 = order < siblingOrder ? completed.getWinnerId() : sibling.getWinnerId();
        Long w2 = order < siblingOrder ? sibling.getWinnerId() : completed.getWinnerId();

        Match next = Match.builder()
                .tournamentId(tournamentId)
                .roundNumber(nextRound)
                .matchOrder(nextOrder)
                .player1Id(w1)
                .player2Id(w2)
                .status(MatchStatus.SCHEDULED)
                .build();
        return List.of(next);
    }

    static int nextPowerOfTwo(int n) {
        int p = 1;
        while (p < n) p <<= 1;
        return p;
    }

    static int[] bracketOrder(int size) {
        int[] order = new int[]{1, 2};
        while (order.length < size) {
            int n = order.length * 2;
            int[] next = new int[n];
            for (int i = 0; i < order.length; i++) {
                next[i * 2] = order[i];
                next[i * 2 + 1] = n + 1 - order[i];
            }
            order = next;
        }
        return order;
    }
}
