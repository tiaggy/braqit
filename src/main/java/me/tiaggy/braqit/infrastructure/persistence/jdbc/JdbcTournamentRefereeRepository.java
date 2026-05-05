package me.tiaggy.braqit.infrastructure.persistence.jdbc;

import me.tiaggy.braqit.domain.port.TournamentRefereeRepository;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;

import javax.sql.DataSource;
import java.sql.Connection;
import java.sql.PreparedStatement;
import java.sql.ResultSet;
import java.sql.SQLException;
import java.util.ArrayList;
import java.util.List;

public class JdbcTournamentRefereeRepository implements TournamentRefereeRepository {

    private static final Logger log = LoggerFactory.getLogger(JdbcTournamentRefereeRepository.class);

    private final DataSource ds;

    public JdbcTournamentRefereeRepository(DataSource ds) {
        this.ds = ds;
    }

    @Override
    public void assign(long tournamentId, long userId) {
        try (Connection c = ds.getConnection();
             PreparedStatement ps = c.prepareStatement(
                     "INSERT INTO tournament_referees(tournament_id, user_id) VALUES (?, ?) "
                             + "ON CONFLICT DO NOTHING")) {
            ps.setLong(1, tournamentId);
            ps.setLong(2, userId);
            ps.executeUpdate();
        } catch (SQLException e) {
            log.error("assign referee failed", e);
            throw new RuntimeException(e);
        }
    }

    @Override
    public void unassign(long tournamentId, long userId) {
        try (Connection c = ds.getConnection();
             PreparedStatement ps = c.prepareStatement(
                     "DELETE FROM tournament_referees WHERE tournament_id = ? AND user_id = ?")) {
            ps.setLong(1, tournamentId);
            ps.setLong(2, userId);
            ps.executeUpdate();
        } catch (SQLException e) {
            log.error("unassign referee failed", e);
            throw new RuntimeException(e);
        }
    }

    @Override
    public List<Long> findRefereeUserIds(long tournamentId) {
        List<Long> out = new ArrayList<>();
        try (Connection c = ds.getConnection();
             PreparedStatement ps = c.prepareStatement(
                     "SELECT user_id FROM tournament_referees WHERE tournament_id = ?")) {
            ps.setLong(1, tournamentId);
            try (ResultSet rs = ps.executeQuery()) {
                while (rs.next()) out.add(rs.getLong(1));
            }
        } catch (SQLException e) {
            log.error("findRefereeUserIds failed", e);
            throw new RuntimeException(e);
        }
        return out;
    }

    @Override
    public boolean isAssigned(long tournamentId, long userId) {
        try (Connection c = ds.getConnection();
             PreparedStatement ps = c.prepareStatement(
                     "SELECT 1 FROM tournament_referees WHERE tournament_id = ? AND user_id = ?")) {
            ps.setLong(1, tournamentId);
            ps.setLong(2, userId);
            try (ResultSet rs = ps.executeQuery()) {
                return rs.next();
            }
        } catch (SQLException e) {
            log.error("isAssigned failed", e);
            throw new RuntimeException(e);
        }
    }
}
