package me.tiaggy.braqit.infrastructure.persistence.jdbc;

import me.tiaggy.braqit.domain.model.User;
import me.tiaggy.braqit.domain.model.enums.Role;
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

public class JdbcUserRepository implements me.tiaggy.braqit.domain.port.UserRepository {

    private static final Logger log = LoggerFactory.getLogger(JdbcUserRepository.class);

    private static final String COLS =
            "id, username, password_hash, salt, role, locale, player_id, must_change_password, initial_password_plaintext";

    private final DataSource ds;

    public JdbcUserRepository(DataSource ds) {
        this.ds = ds;
    }

    public Optional<User> findByUsername(String username) {
        String sql = "SELECT " + COLS + " FROM users WHERE username = ?";
        try (Connection c = ds.getConnection();
             PreparedStatement ps = c.prepareStatement(sql)) {
            ps.setString(1, username);
            try (ResultSet rs = ps.executeQuery()) {
                if (rs.next()) return Optional.of(map(rs));
            }
        } catch (SQLException e) {
            log.error("findByUsername failed for {}", username, e);
            throw new RuntimeException(e);
        }
        return Optional.empty();
    }

    public Optional<User> findById(long id) {
        String sql = "SELECT " + COLS + " FROM users WHERE id = ?";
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

    public Optional<User> findByPlayerId(long playerId) {
        String sql = "SELECT " + COLS + " FROM users WHERE player_id = ?";
        try (Connection c = ds.getConnection();
             PreparedStatement ps = c.prepareStatement(sql)) {
            ps.setLong(1, playerId);
            try (ResultSet rs = ps.executeQuery()) {
                if (rs.next()) return Optional.of(map(rs));
            }
        } catch (SQLException e) {
            log.error("findByPlayerId failed for {}", playerId, e);
            throw new RuntimeException(e);
        }
        return Optional.empty();
    }

    public List<User> findAll() {
        try (Connection c = ds.getConnection();
             PreparedStatement ps = c.prepareStatement("SELECT " + COLS + " FROM users ORDER BY role, username");
             ResultSet rs = ps.executeQuery()) {
            List<User> out = new ArrayList<>();
            while (rs.next()) out.add(map(rs));
            return out;
        } catch (SQLException e) {
            log.error("findAll users failed", e);
            throw new RuntimeException(e);
        }
    }

    public List<User> findByRole(Role role) {
        try (Connection c = ds.getConnection();
             PreparedStatement ps = c.prepareStatement("SELECT " + COLS + " FROM users WHERE role = ? ORDER BY username")) {
            ps.setString(1, role.name());
            try (ResultSet rs = ps.executeQuery()) {
                List<User> out = new ArrayList<>();
                while (rs.next()) out.add(map(rs));
                return out;
            }
        } catch (SQLException e) {
            log.error("findByRole failed for {}", role, e);
            throw new RuntimeException(e);
        }
    }

    public long insert(User u) {
        String sql = "INSERT INTO users(username, password_hash, salt, role, locale, player_id, must_change_password, initial_password_plaintext) " +
                     "VALUES (?, ?, ?, ?, ?, ?, ?, ?)";
        try (Connection c = ds.getConnection();
             PreparedStatement ps = c.prepareStatement(sql, Statement.RETURN_GENERATED_KEYS)) {
            ps.setString(1, u.getUsername());
            ps.setString(2, u.getPasswordHash());
            ps.setString(3, u.getSalt());
            ps.setString(4, u.getRole().name());
            ps.setString(5, u.getLocale() == null ? "sk" : u.getLocale());
            if (u.getPlayerId() == null) ps.setNull(6, Types.BIGINT); else ps.setLong(6, u.getPlayerId());
            ps.setBoolean(7, Boolean.TRUE.equals(u.getMustChangePassword()));
            ps.setString(8, u.getInitialPasswordPlaintext());
            ps.executeUpdate();
            try (ResultSet rs = ps.getGeneratedKeys()) {
                if (rs.next()) return rs.getLong(1);
            }
        } catch (SQLException e) {
            log.error("insert user failed for {}", u.getUsername(), e);
            throw new RuntimeException(e);
        }
        throw new IllegalStateException("Could not retrieve generated key");
    }

    public void delete(long userId) {
        try (Connection c = ds.getConnection();
             PreparedStatement ps = c.prepareStatement("DELETE FROM users WHERE id = ?")) {
            ps.setLong(1, userId);
            ps.executeUpdate();
        } catch (SQLException e) {
            log.error("delete user {} failed", userId, e);
            throw new RuntimeException(e);
        }
    }

    public void changePassword(long userId, String passwordHash, String salt) {
        String sql = "UPDATE users SET password_hash = ?, salt = ?, must_change_password = FALSE, "
                + "initial_password_plaintext = NULL WHERE id = ?";
        try (Connection c = ds.getConnection();
             PreparedStatement ps = c.prepareStatement(sql)) {
            ps.setString(1, passwordHash);
            ps.setString(2, salt);
            ps.setLong(3, userId);
            ps.executeUpdate();
        } catch (SQLException e) {
            log.error("changePassword failed for {}", userId, e);
            throw new RuntimeException(e);
        }
    }

    private User map(ResultSet rs) throws SQLException {
        return User.builder()
                .id(rs.getLong("id"))
                .username(rs.getString("username"))
                .passwordHash(rs.getString("password_hash"))
                .salt(rs.getString("salt"))
                .role(Role.valueOf(rs.getString("role")))
                .locale(rs.getString("locale"))
                .playerId(rs.getObject("player_id") == null ? null : rs.getLong("player_id"))
                .mustChangePassword(rs.getBoolean("must_change_password"))
                .initialPasswordPlaintext(rs.getString("initial_password_plaintext"))
                .build();
    }
}
