package me.tiaggy.braqit.domain.service.bracket;

import me.tiaggy.braqit.domain.model.Match;
import me.tiaggy.braqit.domain.model.Player;

import java.util.List;

public interface BracketStrategy {
    List<Match> generate(long tournamentId, List<Player> seededPlayers);
    List<Match> onMatchCompleted(long tournamentId, Match completed, List<Match> existing);
}
