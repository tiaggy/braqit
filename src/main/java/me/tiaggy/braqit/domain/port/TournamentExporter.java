package me.tiaggy.braqit.domain.port;

import java.io.File;

public interface TournamentExporter {
    void exportTournament(long tournamentId, File destination) throws Exception;
}
