package me.tiaggy.braqit.domain.service.sport;

public class FootballRules implements SportRules {
    @Override public double winPoints()     { return 3.0; }
    @Override public double drawPoints()    { return 1.0; }
    @Override public boolean drawsAllowed() { return true; }
}
