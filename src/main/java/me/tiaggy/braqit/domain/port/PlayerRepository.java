package me.tiaggy.braqit.domain.port;

import me.tiaggy.braqit.domain.model.Player;

import java.util.List;
import java.util.Optional;

public interface PlayerRepository {
    List<Player> findAll();
    Optional<Player> findById(long id);
    long insert(Player p);
    void update(Player p);
    void delete(long id);
}
