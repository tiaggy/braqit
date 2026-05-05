package me.tiaggy.braqit.domain.service.bracket;

import me.tiaggy.braqit.domain.model.enums.Format;

import java.util.EnumMap;
import java.util.Map;

public final class BracketEngine {

    private static final Map<Format, BracketStrategy> STRATEGIES = new EnumMap<>(Format.class);
    static {
        STRATEGIES.put(Format.SINGLE_ELIMINATION, new SingleEliminationStrategy());
        STRATEGIES.put(Format.ROUND_ROBIN, new RoundRobinStrategy());
    }

    private BracketEngine() {}

    public static BracketStrategy of(Format format) {
        BracketStrategy s = STRATEGIES.get(format);
        if (s == null) throw new IllegalArgumentException("Unsupported format: " + format);
        return s;
    }
}
