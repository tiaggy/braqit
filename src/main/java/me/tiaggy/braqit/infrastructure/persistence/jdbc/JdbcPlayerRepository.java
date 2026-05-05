package me.tiaggy.braqit.infrastructure.persistence.jdbc;

import me.tiaggy.braqit.domain.model.Player;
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

public class JdbcPlayerRepository implements me.tiaggy.braqit.domain.port.PlayerRepository {

    private static final Logger log = LoggerFactory.getLogger(JdbcPlayerRepository.class);

    private static final String COLS = "id, full_name, fide_id, country, phone, iban, created_at";

    private final DataSource ds;

    public JdbcPlayerRepository(DataSource ds) {
        this.ds = ds;
    }

    public List<Player> findAll() {
        try (Connection c = ds.getConnection();
             PreparedStatement ps = c.prepareStatement("SELECT " + COLS + " FROM players ORDER BY full_name");
             ResultSet rs = ps.executeQuery()) {
            List<Player> out = new ArrayList<>();
            while (rs.next()) out.add(map(rs));
            return out;
        } catch (SQLException e) {
            log.error("findAll failed", e);
            throw new RuntimeException(e);
        }
    }

    public Optional<Player> findById(long id) {
        try (Connection c = ds.getConnection();
             PreparedStatement ps = c.prepareStatement("SELECT " + COLS + " FROM players WHERE id = ?")) {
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

    public long insert(Player p) {
        String sql = "INSERT INTO players(full_name, fide_id, country, phone, iban) VALUES (?, ?, ?, ?, ?)";
        try (Connection c = ds.getConnection();
             PreparedStatement ps = c.prepareStatement(sql, Statement.RETURN_GENERATED_KEYS)) {
            bind(ps, p);
            ps.executeUpdate();
            try (ResultSet rs = ps.getGeneratedKeys()) {
                if (rs.next()) return rs.getLong(1);
            }
        } catch (SQLException e) {
            log.error("insert failed for {}", p.getFullName(), e);
            throw new RuntimeException(e);
        }
        throw new IllegalStateException("Could not retrieve generated key");
    }

    public void update(Player p) {
        String sql = "UPDATE players SET full_name = ?, fide_id = ?, country = ?, phone = ?, iban = ? WHERE id = ?";
        try (Connection c = ds.getConnection();
             PreparedStatement ps = c.prepareStatement(sql)) {
            bind(ps, p);
            ps.setLong(6, p.getId());
            ps.executeUpdate();
        } catch (SQLException e) {
            log.error("update failed for {}", p.getId(), e);
            throw new RuntimeException(e);
        }
    }

    public void delete(long id) {
        try (Connection c = ds.getConnection();
             PreparedStatement ps = c.prepareStatement("DELETE FROM players WHERE id = ?")) {
            ps.setLong(1, id);
            ps.executeUpdate();
        } catch (SQLException e) {
            log.error("delete failed for {}", id, e);
            throw new RuntimeException(e);
        }
    }

    private void bind(PreparedStatement ps, Player p) throws SQLException {
        ps.setString(1, p.getFullName());
        ps.setString(2, p.getFideId());
        ps.setString(3, p.getCountry());
        ps.setString(4, p.getPhone());
        ps.setString(5, p.getIban());
    }

    private Player map(ResultSet rs) throws SQLException {
        LocalDateTime ts = SqlDates.getTs(rs, "created_at");
        return Player.builder()
                .id(rs.getLong("id"))
                .fullName(rs.getString("full_name"))
                .fideId(rs.getString("fide_id"))
                .country(rs.getString("country"))
                .phone(rs.getString("phone"))
                .iban(rs.getString("iban"))
                .createdAt(ts == null ? LocalDateTime.now() : ts)
                .build();
    }
}
