package me.tiaggy.braqit.domain.service.bracket;

import me.tiaggy.braqit.domain.model.Match;
import me.tiaggy.braqit.domain.model.Player;
import me.tiaggy.braqit.domain.model.enums.MatchStatus;

import java.util.ArrayList;
import java.util.Collections;
import java.util.List;

public class RoundRobinStrategy implements BracketStrategy {

    @Override
    public List<Match> generate(long tournamentId, List<Player> seededPlayers) {
        List<Player> work = new ArrayList<>(seededPlayers);
        boolean odd = work.size() % 2 == 1;
        if (odd) work.add(null);
        int n = work.size();
        int rounds = n - 1;

        List<Match> matches = new ArrayList<>();
        for (int r = 0; r < rounds; r++) {
            for (int i = 0; i < n / 2; i++) {
                Player p1 = work.get(i);
                Player p2 = work.get(n - 1 - i);
                if (p1 == null || p2 == null) {
                    matches.add(Match.builder()
                            .tournamentId(tournamentId)
                            .roundNumber(r + 1)
                            .matchOrder(i + 1)
                            .player1Id(p1 == null ? null : p1.getId())
                            .player2Id(p2 == null ? null : p2.getId())
                            .winnerId(p1 == null ? (p2 == null ? null : p2.getId()) : p1.getId())
                            .scoreText("BYE")
                            .status(MatchStatus.BYE)
                            .build());
                } else {
                    matches.add(Match.builder()
                            .tournamentId(tournamentId)
                            .roundNumber(r + 1)
                            .matchOrder(i + 1)
                            .player1Id(p1.getId())
                            .player2Id(p2.getId())
                            .status(MatchStatus.SCHEDULED)
                            .build());
                }
            }
            Collections.rotate(work.subList(1, n), 1);
        }
        return matches;
    }

    @Override
    public List<Match> onMatchCompleted(long tournamentId, Match completed, List<Match> existing) {
        return List.of();
    }
}
