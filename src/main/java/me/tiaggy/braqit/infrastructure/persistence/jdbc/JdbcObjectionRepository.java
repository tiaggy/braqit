package me.tiaggy.braqit.infrastructure.persistence.jdbc;

import me.tiaggy.braqit.domain.model.MatchObjection;
import me.tiaggy.braqit.domain.model.enums.ObjectionStatus;
import me.tiaggy.braqit.domain.port.ObjectionRepository;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;

import javax.sql.DataSource;
import java.sql.Connection;
import java.sql.PreparedStatement;
import java.sql.ResultSet;
import java.sql.SQLException;
import java.sql.Statement;
import java.time.LocalDateTime;
import java.util.ArrayList;
import java.util.List;
import java.util.Optional;

public class JdbcObjectionRepository implements ObjectionRepository {

    private static final Logger log = LoggerFactory.getLogger(JdbcObjectionRepository.class);

    private static final String SELECT_COLS =
            "id, match_id, player_id, reason, status, created_at, " +
            "resolved_at, resolved_by_user_id, resolution_note";

    private final DataSource ds;

    public JdbcObjectionRepository(DataSource ds) {
        this.ds = ds;
    }

    @Override
    public long insert(MatchObjection o) {
        String sql = "INSERT INTO match_objections(match_id, player_id, reason, status) VALUES (?, ?, ?, ?)";
        try (Connection c = ds.getConnection();
             PreparedStatement ps = c.prepareStatement(sql, Statement.RETURN_GENERATED_KEYS)) {
            ps.setLong(1, o.getMatchId());
            ps.setLong(2, o.getPlayerId());
            ps.setString(3, o.getReason());
            ps.setString(4, (o.getStatus() == null ? ObjectionStatus.PENDING : o.getStatus()).name());
            ps.executeUpdate();
            try (ResultSet rs = ps.getGeneratedKeys()) {
                if (rs.next()) return rs.getLong(1);
            }
        } catch (SQLException e) {
            log.error("insert objection failed", e);
            throw new RuntimeException(e);
        }
        throw new IllegalStateException("Could not retrieve generated key");
    }

    @Override
    public Optional<MatchObjection> findById(long id) {
        String sql = "SELECT " + SELECT_COLS + " FROM match_objections WHERE id = ?";
        try (Connection c = ds.getConnection();
             PreparedStatement ps = c.prepareStatement(sql)) {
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

    @Override
    public Optional<MatchObjection> findByMatchAndPlayer(long matchId, long playerId) {
        String sql = "SELECT " + SELECT_COLS + " FROM match_objections WHERE match_id = ? AND player_id = ?";
        try (Connection c = ds.getConnection();
             PreparedStatement ps = c.prepareStatement(sql)) {
            ps.setLong(1, matchId);
            ps.setLong(2, playerId);
            try (ResultSet rs = ps.executeQuery()) {
                if (rs.next()) return Optional.of(map(rs));
            }
        } catch (SQLException e) {
            log.error("findByMatchAndPlayer failed", e);
            throw new RuntimeException(e);
        }
        return Optional.empty();
    }

    @Override
    public Optional<MatchObjection> findByMatch(long matchId) {
        String sql = "SELECT " + SELECT_COLS + " FROM match_objections WHERE match_id = ? ORDER BY id DESC LIMIT 1";
        try (Connection c = ds.getConnection();
             PreparedStatement ps = c.prepareStatement(sql)) {
            ps.setLong(1, matchId);
            try (ResultSet rs = ps.executeQuery()) {
                if (rs.next()) return Optional.of(map(rs));
            }
        } catch (SQLException e) {
            log.error("findByMatch failed", e);
            throw new RuntimeException(e);
        }
        return Optional.empty();
    }

    @Override
    public List<MatchObjection> findByTournament(long tournamentId) {
        String sql = "SELECT " + prefixed("o.") + " FROM match_objections o JOIN matches m ON m.id = o.match_id "
                + "WHERE m.tournament_id = ? ORDER BY o.id";
        return list(sql, tournamentId);
    }

    @Override
    public List<MatchObjection> findPendingByTournament(long tournamentId) {
        String sql = "SELECT " + prefixed("o.") + " FROM match_objections o JOIN matches m ON m.id = o.match_id "
                + "WHERE m.tournament_id = ? AND o.status = 'PENDING' ORDER BY o.id";
        return list(sql, tournamentId);
    }

    @Override
    public void resolve(long objectionId, ObjectionStatus status, long resolvedByUserId, String note) {
        String sql = "UPDATE match_objections SET status = ?, resolved_at = ?, resolved_by_user_id = ?, resolution_note = ? WHERE id = ?";
        try (Connection c = ds.getConnection();
             PreparedStatement ps = c.prepareStatement(sql)) {
            ps.setString(1, status.name());
            SqlDates.setTs(ps, 2, LocalDateTime.now());
            ps.setLong(3, resolvedByUserId);
            ps.setString(4, note);
            ps.setLong(5, objectionId);
            ps.executeUpdate();
        } catch (SQLException e) {
            log.error("resolve objection {} failed", objectionId, e);
            throw new RuntimeException(e);
        }
    }

    private static String prefixed(String prefix) {
        return prefix + SELECT_COLS.replace(", ", ", " + prefix);
    }

    private List<MatchObjection> list(String sql, long arg) {
        List<MatchObjection> out = new ArrayList<>();
        try (Connection c = ds.getConnection();
             PreparedStatement ps = c.prepareStatement(sql)) {
            ps.setLong(1, arg);
            try (ResultSet rs = ps.executeQuery()) {
                while (rs.next()) out.add(map(rs));
            }
        } catch (SQLException e) {
            log.error("objection list failed", e);
            throw new RuntimeException(e);
        }
        return out;
    }

    private MatchObjection map(ResultSet rs) throws SQLException {
        return MatchObjection.builder()
                .id(rs.getLong("id"))
                .matchId(rs.getLong("match_id"))
                .playerId(rs.getLong("player_id"))
                .reason(rs.getString("reason"))
                .status(ObjectionStatus.valueOf(rs.getString("status")))
                .createdAt(SqlDates.getTs(rs, "created_at"))
                .resolvedAt(SqlDates.getTs(rs, "resolved_at"))
                .resolvedByUserId(rs.getObject("resolved_by_user_id") == null ? null : rs.getLong("resolved_by_user_id"))
                .resolutionNote(rs.getString("resolution_note"))
                .build();
    }
}
