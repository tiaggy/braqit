package me.tiaggy.braqit.domain.port;

import me.tiaggy.braqit.domain.model.Tournament;
import me.tiaggy.braqit.domain.model.enums.TournamentStatus;

import java.util.List;
import java.util.Optional;

public interface TournamentRepository {
    List<Tournament> findAll();
    Optional<Tournament> findById(long id);
    long insert(Tournament t);
    void update(Tournament t);
    void delete(long id);
    void updateStatus(long id, TournamentStatus status);

    boolean compareAndSetStatus(long id, TournamentStatus expected, TournamentStatus next);
}
