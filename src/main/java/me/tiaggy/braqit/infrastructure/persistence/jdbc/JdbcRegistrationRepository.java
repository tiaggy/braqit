package me.tiaggy.braqit.infrastructure.persistence.jdbc;

import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import me.tiaggy.braqit.domain.model.Registration;

import javax.sql.DataSource;
import java.sql.Connection;
import java.sql.PreparedStatement;
import java.sql.ResultSet;
import java.sql.SQLException;
import java.sql.Types;
import java.util.ArrayList;
import java.util.List;

public class JdbcRegistrationRepository implements me.tiaggy.braqit.domain.port.RegistrationRepository {

    private static final Logger log = LoggerFactory.getLogger(JdbcRegistrationRepository.class);

    private final DataSource ds;

    public JdbcRegistrationRepository(DataSource ds) {
        this.ds = ds;
    }

    public List<Registration> findByTournament(long tournamentId) {
        try (Connection c = ds.getConnection();
             PreparedStatement ps = c.prepareStatement(
                     "SELECT tournament_id, player_id, seed FROM registrations WHERE tournament_id = ? "
                             + "ORDER BY seed NULLS LAST, player_id")) {
            ps.setLong(1, tournamentId);
            try (ResultSet rs = ps.executeQuery()) {
                List<Registration> out = new ArrayList<>();
                while (rs.next()) out.add(map(rs));
                return out;
            }
        } catch (SQLException e) {
            log.error("findByTournament failed for {}", tournamentId, e);
            throw new RuntimeException(e);
        }
    }

    public void insert(Registration r) {
        try (Connection c = ds.getConnection();
             PreparedStatement ps = c.prepareStatement(
                     "INSERT INTO registrations(tournament_id, player_id, seed) VALUES (?, ?, ?) "
                             + "ON CONFLICT (tournament_id, player_id) DO NOTHING")) {
            ps.setLong(1, r.getTournamentId());
            ps.setLong(2, r.getPlayerId());
            if (r.getSeed() == null) ps.setNull(3, Types.INTEGER); else ps.setInt(3, r.getSeed());
            ps.executeUpdate();
        } catch (SQLException e) {
            log.error("insert registration failed", e);
            throw new RuntimeException(e);
        }
    }

    public void delete(long tournamentId, long playerId) {
        try (Connection c = ds.getConnection();
             PreparedStatement ps = c.prepareStatement(
                     "DELETE FROM registrations WHERE tournament_id = ? AND player_id = ?")) {
            ps.setLong(1, tournamentId);
            ps.setLong(2, playerId);
            ps.executeUpdate();
        } catch (SQLException e) {
            log.error("delete registration failed", e);
            throw new RuntimeException(e);
        }
    }

    private Registration map(ResultSet rs) throws SQLException {
        return Registration.builder()
                .tournamentId(rs.getLong("tournament_id"))
                .playerId(rs.getLong("player_id"))
                .seed(rs.getObject("seed") == null ? null : rs.getInt("seed"))
                .build();
    }
}
