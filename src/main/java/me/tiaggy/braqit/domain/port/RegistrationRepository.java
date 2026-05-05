package me.tiaggy.braqit.domain.port;

import me.tiaggy.braqit.domain.model.Registration;

import java.util.List;

public interface RegistrationRepository {
    List<Registration> findByTournament(long tournamentId);
    void insert(Registration r);
    void delete(long tournamentId, long playerId);
}
