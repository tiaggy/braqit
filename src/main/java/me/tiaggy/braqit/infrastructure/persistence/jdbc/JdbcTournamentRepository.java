package me.tiaggy.braqit.infrastructure.persistence.jdbc;

import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import me.tiaggy.braqit.domain.model.Tournament;
import me.tiaggy.braqit.domain.model.enums.Format;
import me.tiaggy.braqit.domain.model.enums.Sport;
import me.tiaggy.braqit.domain.model.enums.TournamentStatus;

import javax.sql.DataSource;
import java.sql.Connection;
import java.sql.PreparedStatement;
import java.sql.ResultSet;
import java.sql.SQLException;
import java.sql.Statement;
import java.sql.Types;
import java.util.ArrayList;
import java.util.List;
import java.util.Optional;

public class JdbcTournamentRepository implements me.tiaggy.braqit.domain.port.TournamentRepository {

    private static final Logger log = LoggerFactory.getLogger(JdbcTournamentRepository.class);

    private static final String COLS =
            "id, name, sport, format, start_date, end_date, location, status, organizer_user_id";

    private final DataSource ds;

    public JdbcTournamentRepository(DataSource ds) {
        this.ds = ds;
    }

    public List<Tournament> findAll() {
        try (Connection c = ds.getConnection();
             PreparedStatement ps = c.prepareStatement(
                     "SELECT " + COLS + " FROM tournaments ORDER BY start_date DESC NULLS LAST, id DESC");
             ResultSet rs = ps.executeQuery()) {
            List<Tournament> out = new ArrayList<>();
            while (rs.next()) out.add(map(rs));
            return out;
        } catch (SQLException e) {
            log.error("findAll failed", e);
            throw new RuntimeException(e);
        }
    }

    public Optional<Tournament> findById(long id) {
        try (Connection c = ds.getConnection();
             PreparedStatement ps = c.prepareStatement("SELECT " + COLS + " FROM tournaments WHERE id = ?")) {
            ps.setLong(1, id);
            try (ResultSet rs = ps.executeQuery()) {
                if (rs.next()) return Optional.of(map(rs));
            }
        } catch (SQLException e) {
            log.error("findById failed for {}", id, e);
            throw new RuntimeException(e);
        }
        return Optional.empty();
    }

    public long insert(Tournament t) {
        String sql = "INSERT INTO tournaments(name, sport, format, start_date, end_date, location, status, organizer_user_id) "
                + "VALUES (?, ?, ?, ?, ?, ?, ?, ?)";
        try (Connection c = ds.getConnection();
             PreparedStatement ps = c.prepareStatement(sql, Statement.RETURN_GENERATED_KEYS)) {
            bind(ps, t);
            ps.executeUpdate();
            try (ResultSet rs = ps.getGeneratedKeys()) {
                if (rs.next()) return rs.getLong(1);
            }
        } catch (SQLException e) {
            log.error("insert failed", e);
            throw new RuntimeException(e);
        }
        throw new IllegalStateException("Could not retrieve generated key");
    }

    public void update(Tournament t) {
        String sql = "UPDATE tournaments SET name = ?, sport = ?, format = ?, start_date = ?, end_date = ?, "
                + "location = ?, status = ?, organizer_user_id = ? WHERE id = ?";
        try (Connection c = ds.getConnection();
             PreparedStatement ps = c.prepareStatement(sql)) {
            bind(ps, t);
            ps.setLong(9, t.getId());
            ps.executeUpdate();
        } catch (SQLException e) {
            log.error("update failed for {}", t.getId(), e);
            throw new RuntimeException(e);
        }
    }

    public void delete(long id) {
        try (Connection c = ds.getConnection();
             PreparedStatement ps = c.prepareStatement("DELETE FROM tournaments WHERE id = ?")) {
            ps.setLong(1, id);
            ps.executeUpdate();
        } catch (SQLException e) {
            log.error("delete failed for {}", id, e);
            throw new RuntimeException(e);
        }
    }

    public void updateStatus(long id, TournamentStatus status) {
        try (Connection c = ds.getConnection();
             PreparedStatement ps = c.prepareStatement("UPDATE tournaments SET status = ? WHERE id = ?")) {
            ps.setString(1, status.name());
            ps.setLong(2, id);
            ps.executeUpdate();
        } catch (SQLException e) {
            log.error("updateStatus failed for {}", id, e);
            throw new RuntimeException(e);
        }
    }

    /**
     * Conditional status flip — used by BracketAdvancer's auto-finish path so two
     * subscribers racing on the last match can't both audit "FINISH". Returns true
     * if exactly this caller flipped the row.
     */
    @Override
    public boolean compareAndSetStatus(long id, TournamentStatus expected, TournamentStatus next) {
        try (Connection c = ds.getConnection();
             PreparedStatement ps = c.prepareStatement(
                     "UPDATE tournaments SET status = ? WHERE id = ? AND status = ?")) {
            ps.setString(1, next.name());
            ps.setLong(2, id);
            ps.setString(3, expected.name());
            return ps.executeUpdate() == 1;
        } catch (SQLException e) {
            log.error("compareAndSetStatus failed for {}", id, e);
            throw new RuntimeException(e);
        }
    }

    private void bind(PreparedStatement ps, Tournament t) throws SQLException {
        ps.setString(1, t.getName());
        ps.setString(2, t.getSport().name());
        ps.setString(3, t.getFormat().name());
        SqlDates.setDate(ps, 4, t.getStartDate());
        SqlDates.setDate(ps, 5, t.getEndDate());
        ps.setString(6, t.getLocation());
        ps.setString(7, t.getStatus().name());
        if (t.getOrganizerUserId() == null) ps.setNull(8, Types.BIGINT); else ps.setLong(8, t.getOrganizerUserId());
    }

    private Tournament map(ResultSet rs) throws SQLException {
        return Tournament.builder()
                .id(rs.getLong("id"))
                .name(rs.getString("name"))
                .sport(Sport.valueOf(rs.getString("sport")))
                .format(Format.valueOf(rs.getString("format")))
                .startDate(SqlDates.getDate(rs, "start_date"))
                .endDate(SqlDates.getDate(rs, "end_date"))
                .location(rs.getString("location"))
                .status(TournamentStatus.valueOf(rs.getString("status")))
                .organizerUserId(rs.getObject("organizer_user_id") == null ? null : rs.getLong("organizer_user_id"))
                .build();
    }
}
