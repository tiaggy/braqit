package me.tiaggy.braqit.infrastructure.persistence.jdbc;

import me.tiaggy.braqit.domain.model.Match;
import me.tiaggy.braqit.domain.model.enums.MatchStatus;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;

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

public class JdbcMatchRepository implements me.tiaggy.braqit.domain.port.MatchRepository {

    private static final Logger log = LoggerFactory.getLogger(JdbcMatchRepository.class);

    private static final String SELECT_COLS =
            "id, tournament_id, round_number, match_order, player1_id, player2_id, winner_id, " +
            "score_text, played_at, referee_user_id, status";

    private final DataSource ds;

    public JdbcMatchRepository(DataSource ds) {
        this.ds = ds;
    }

    public List<Match> findByTournament(long tournamentId) {
        try (Connection c = ds.getConnection();
             PreparedStatement ps = c.prepareStatement(
                     "SELECT " + SELECT_COLS + " FROM matches WHERE tournament_id = ? "
                             + "ORDER BY round_number, match_order")) {
            ps.setLong(1, tournamentId);
            return list(ps);
        } catch (SQLException e) {
            log.error("findByTournament failed for {}", tournamentId, e);
            throw new RuntimeException(e);
        }
    }

    public Optional<Match> findById(long id) {
        try (Connection c = ds.getConnection();
             PreparedStatement ps = c.prepareStatement("SELECT " + SELECT_COLS + " FROM matches WHERE id = ?")) {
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

    public List<Match> findByPlayer(long playerId) {
        try (Connection c = ds.getConnection();
             PreparedStatement ps = c.prepareStatement(
                     "SELECT " + SELECT_COLS + " FROM matches WHERE (player1_id = ? OR player2_id = ?) "
                             + "AND status = 'COMPLETED' ORDER BY played_at DESC")) {
            ps.setLong(1, playerId);
            ps.setLong(2, playerId);
            return list(ps);
        } catch (SQLException e) {
            log.error("findByPlayer failed", e);
            throw new RuntimeException(e);
        }
    }

    public long insert(Match m) {
        String sql = "INSERT INTO matches(tournament_id, round_number, match_order, player1_id, player2_id, winner_id, " +
                "score_text, played_at, referee_user_id, status) " +
                "VALUES (?, ?, ?, ?, ?, ?, ?, ?, ?, ?) " +
                "ON CONFLICT (tournament_id, round_number, match_order) DO NOTHING " +
                "RETURNING id";
        try (Connection c = ds.getConnection();
             PreparedStatement ps = c.prepareStatement(sql)) {
            bind(ps, m);
            try (ResultSet rs = ps.executeQuery()) {
                if (rs.next()) return rs.getLong(1);
            }
        } catch (SQLException e) {
            log.error("insert match failed", e);
            throw new RuntimeException(e);
        }
        return findIdByCoords(m.getTournamentId(), m.getRoundNumber(), m.getMatchOrder());
    }

    private long findIdByCoords(long tournamentId, int round, int order) {
        try (Connection c = ds.getConnection();
             PreparedStatement ps = c.prepareStatement(
                     "SELECT id FROM matches WHERE tournament_id = ? AND round_number = ? AND match_order = ?")) {
            ps.setLong(1, tournamentId);
            ps.setInt(2, round);
            ps.setInt(3, order);
            try (ResultSet rs = ps.executeQuery()) {
                if (rs.next()) return rs.getLong(1);
            }
        } catch (SQLException e) {
            log.error("findIdByCoords failed", e);
            throw new RuntimeException(e);
        }
        throw new IllegalStateException("Match disappeared after ON CONFLICT");
    }

    public void update(Match m) {
        String sql = "UPDATE matches SET tournament_id = ?, round_number = ?, match_order = ?, player1_id = ?, " +
                "player2_id = ?, winner_id = ?, score_text = ?, played_at = ?, referee_user_id = ?, status = ? " +
                "WHERE id = ?";
        try (Connection c = ds.getConnection();
             PreparedStatement ps = c.prepareStatement(sql)) {
            bind(ps, m);
            ps.setLong(11, m.getId());
            ps.executeUpdate();
        } catch (SQLException e) {
            log.error("update match {} failed", m.getId(), e);
            throw new RuntimeException(e);
        }
    }

    @Override
    public boolean tryRecordScore(long matchId, String scoreText, Long winnerId,
                                  Long refereeUserId, java.time.LocalDateTime playedAt) {
        String sql = "UPDATE matches SET score_text = ?, winner_id = ?, status = 'COMPLETED', "
                + "played_at = ?, referee_user_id = ? "
                + "WHERE id = ? AND status IN ('SCHEDULED', 'IN_PROGRESS', 'COMPLETED')";
        try (Connection c = ds.getConnection();
             PreparedStatement ps = c.prepareStatement(sql)) {
            ps.setString(1, scoreText);
            if (winnerId == null) ps.setNull(2, Types.BIGINT); else ps.setLong(2, winnerId);
            SqlDates.setTs(ps, 3, playedAt);
            if (refereeUserId == null) ps.setNull(4, Types.BIGINT); else ps.setLong(4, refereeUserId);
            ps.setLong(5, matchId);
            return ps.executeUpdate() == 1;
        } catch (SQLException e) {
            log.error("tryRecordScore failed for {}", matchId, e);
            throw new RuntimeException(e);
        }
    }

    public void deleteByTournamentNonCompleted(long tournamentId) {
        try (Connection c = ds.getConnection();
             PreparedStatement ps = c.prepareStatement("DELETE FROM matches WHERE tournament_id = ? AND status <> 'COMPLETED'")) {
            ps.setLong(1, tournamentId);
            ps.executeUpdate();
        } catch (SQLException e) {
            log.error("deleteByTournamentNonCompleted failed", e);
            throw new RuntimeException(e);
        }
    }

    private void bind(PreparedStatement ps, Match m) throws SQLException {
        ps.setLong(1, m.getTournamentId());
        ps.setInt(2, m.getRoundNumber());
        ps.setInt(3, m.getMatchOrder());
        setNullableLong(ps, 4, m.getPlayer1Id());
        setNullableLong(ps, 5, m.getPlayer2Id());
        setNullableLong(ps, 6, m.getWinnerId());
        ps.setString(7, m.getScoreText());
        SqlDates.setTs(ps, 8, m.getPlayedAt());
        setNullableLong(ps, 9, m.getRefereeUserId());
        ps.setString(10, m.getStatus().name());
    }

    private static void setNullableLong(PreparedStatement ps, int idx, Long v) throws SQLException {
        if (v == null) ps.setNull(idx, Types.BIGINT);
        else ps.setLong(idx, v);
    }

    private List<Match> list(PreparedStatement ps) throws SQLException {
        try (ResultSet rs = ps.executeQuery()) {
            List<Match> out = new ArrayList<>();
            while (rs.next()) out.add(map(rs));
            return out;
        }
    }

    private Match map(ResultSet rs) throws SQLException {
        return Match.builder()
                .id(rs.getLong("id"))
                .tournamentId(rs.getLong("tournament_id"))
                .roundNumber(rs.getInt("round_number"))
                .matchOrder(rs.getInt("match_order"))
                .player1Id(rs.getObject("player1_id") == null ? null : rs.getLong("player1_id"))
                .player2Id(rs.getObject("player2_id") == null ? null : rs.getLong("player2_id"))
                .winnerId(rs.getObject("winner_id") == null ? null : rs.getLong("winner_id"))
                .scoreText(rs.getString("score_text"))
                .playedAt(SqlDates.getTs(rs, "played_at"))
                .refereeUserId(rs.getObject("referee_user_id") == null ? null : rs.getLong("referee_user_id"))
                .status(MatchStatus.valueOf(rs.getString("status")))
                .build();
    }
}
