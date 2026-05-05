package me.tiaggy.braqit.domain.service;

import me.tiaggy.braqit.domain.model.Match;
import me.tiaggy.braqit.domain.model.Player;
import me.tiaggy.braqit.domain.model.PlayerStanding;
import me.tiaggy.braqit.domain.model.Tournament;
import me.tiaggy.braqit.domain.model.enums.MatchStatus;
import me.tiaggy.braqit.domain.service.sport.SportRules;
import me.tiaggy.braqit.domain.service.sport.SportRulesRegistry;

import java.util.Comparator;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.stream.Collectors;

public class StandingsCalculator {

    public List<PlayerStanding> calculate(Tournament tournament, List<Player> registered, List<Match> matches) {
        SportRules rules = SportRulesRegistry.forSport(tournament.getSport());

        Map<Long, PlayerStanding> stats = new HashMap<>();
        for (Player p : registered) {
            stats.put(p.getId(), PlayerStanding.builder()
                    .playerId(p.getId())
                    .playerName(p.getFullName())
                    .build());
        }

        for (Match m : matches) {
            if (m.getStatus() != MatchStatus.COMPLETED) continue;
            PlayerStanding p1 = m.getPlayer1Id() == null ? null : stats.get(m.getPlayer1Id());
            PlayerStanding p2 = m.getPlayer2Id() == null ? null : stats.get(m.getPlayer2Id());
            if (p1 != null) p1.setPlayed(p1.getPlayed() + 1);
            if (p2 != null) p2.setPlayed(p2.getPlayed() + 1);

            String s = m.getScoreText() == null ? "" : m.getScoreText();
            boolean draw = isDraw(s);
            if (draw && rules.drawsAllowed()) {
                if (p1 != null) { p1.setDrawn(p1.getDrawn() + 1); p1.setPoints(p1.getPoints() + rules.drawPoints()); }
                if (p2 != null) { p2.setDrawn(p2.getDrawn() + 1); p2.setPoints(p2.getPoints() + rules.drawPoints()); }
            } else if (m.getWinnerId() != null) {
                PlayerStanding winner = stats.get(m.getWinnerId());
                PlayerStanding loser  = (winner == p1) ? p2 : p1;
                if (winner != null) {
                    winner.setWon(winner.getWon() + 1);
                    winner.setPoints(winner.getPoints() + rules.winPoints());
                }
                if (loser != null) loser.setLost(loser.getLost() + 1);
            }
        }
        return stats.values().stream()
                .sorted(Comparator.comparingDouble(PlayerStanding::getPoints).reversed()
                        .thenComparing(PlayerStanding::getWon, Comparator.reverseOrder())
                        .thenComparing(PlayerStanding::getPlayerName))
                .collect(Collectors.toList());
    }

    static boolean isDraw(String s) {
        if (s == null) return false;
        String n = s.trim().toLowerCase();
        if (n.equals("1/2-1/2") || n.equals("0.5-0.5")) return true;
        if (n.matches("^\\d+[:\\-]\\d+$")) {
            String[] parts = n.split("[:\\-]");
            return parts[0].equals(parts[1]);
        }
        return false;
    }
}
