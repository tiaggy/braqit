package me.tiaggy.braqit.domain.service.sport;

import me.tiaggy.braqit.domain.model.enums.Sport;

import java.util.EnumMap;
import java.util.Map;

public final class SportRulesRegistry {

    private static final Map<Sport, SportRules> RULES = new EnumMap<>(Sport.class);
    static {
        RULES.put(Sport.CHESS,    new ChessRules());
        RULES.put(Sport.FOOTBALL, new FootballRules());
        RULES.put(Sport.TENNIS,   new TennisRules());
        RULES.put(Sport.OTHER,    new ChessRules()); // sensible default
    }

    private SportRulesRegistry() {}

    public static SportRules forSport(Sport sport) {
        SportRules r = RULES.get(sport);
        if (r == null) throw new IllegalArgumentException("No rules for sport: " + sport);
        return r;
    }
}
