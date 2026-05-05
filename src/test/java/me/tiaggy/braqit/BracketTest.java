package me.tiaggy.braqit;

import org.junit.jupiter.api.Test;
import me.tiaggy.braqit.domain.model.Match;
import me.tiaggy.braqit.domain.model.Player;
import me.tiaggy.braqit.domain.service.bracket.RoundRobinStrategy;
import me.tiaggy.braqit.domain.service.bracket.SingleEliminationStrategy;
import me.tiaggy.braqit.domain.validation.Validators;

import java.util.ArrayList;
import java.util.List;

import static org.junit.jupiter.api.Assertions.*;

class BracketTest {

    private List<Player> players(int n) {
        List<Player> out = new ArrayList<>();
        for (int i = 1; i <= n; i++) {
            out.add(Player.builder().id((long) i).fullName("P" + i).build());
        }
        return out;
    }

    @Test
    void singleElim_8players_produces4firstRoundMatches() {
        SingleEliminationStrategy s = new SingleEliminationStrategy();
        List<Match> first = s.generate(1L, players(8));
        assertEquals(4, first.size());
        assertEquals(1, first.get(0).getRoundNumber());
        // top seed should face bottom seed
        assertEquals(1L, first.get(0).getPlayer1Id());
        assertEquals(8L, first.get(0).getPlayer2Id());
    }

    @Test
    void singleElim_5players_addsByes() {
        SingleEliminationStrategy s = new SingleEliminationStrategy();
        List<Match> first = s.generate(1L, players(5));
        assertEquals(4, first.size()); // bracket of 8 → 4 first-round
        long byeCount = first.stream().filter(m -> m.getStatus().name().equals("BYE")).count();
        assertEquals(3, byeCount);
    }

    @Test
    void roundRobin_4players_produces6matches_3rounds() {
        RoundRobinStrategy s = new RoundRobinStrategy();
        List<Match> ms = s.generate(1L, players(4));
        assertEquals(6, ms.size());
        long rounds = ms.stream().map(Match::getRoundNumber).distinct().count();
        assertEquals(3, rounds);
    }

    @Test
    void scoreRegex_acceptsCommonFormats() {
        assertTrue(Validators.isScore("1-0"));
        assertTrue(Validators.isScore("0-1"));
        assertTrue(Validators.isScore("1/2-1/2"));
        assertTrue(Validators.isScore("21:15"));
        assertTrue(Validators.isScore("3-2"));
        assertFalse(Validators.isScore("garbage"));
        assertFalse(Validators.isScore("1-0-1"));
    }

    @Test
    void ibanRegex() {
        assertTrue(Validators.isIban("SK0202000000001234567893"));
        assertTrue(Validators.isIban("DE89370400440532013000"));
        assertTrue(Validators.isIban("")); // empty allowed
        assertFalse(Validators.isIban("12345"));
    }

    @Test
    void containsCaseInsensitiveRegex() {
        assertTrue(Validators.containsCaseInsensitive("Magnus Carlsen", "carl"));
        assertTrue(Validators.containsCaseInsensitive("Magnus Carlsen", ""));
        assertFalse(Validators.containsCaseInsensitive("Magnus", "xyz"));
    }
}
