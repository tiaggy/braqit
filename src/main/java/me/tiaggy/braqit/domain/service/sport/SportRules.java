package me.tiaggy.braqit.domain.service.sport;

public interface SportRules {
    double winPoints();
    double drawPoints();
    default double lossPoints() { return 0.0; }
    boolean drawsAllowed();
}
