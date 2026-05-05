package me.tiaggy.braqit.domain.service.sport;

public class ChessRules implements SportRules {
    @Override public double winPoints()     { return 1.0; }
    @Override public double drawPoints()    { return 0.5; }
    @Override public boolean drawsAllowed() { return true; }
}
