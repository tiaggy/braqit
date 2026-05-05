package me.tiaggy.braqit.infrastructure.persistence.jdbc;

import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import me.tiaggy.braqit.domain.model.AuditEntry;

import javax.sql.DataSource;
import java.sql.Connection;
import java.sql.PreparedStatement;
import java.sql.ResultSet;
import java.sql.SQLException;
import java.sql.Types;
import java.util.ArrayList;
import java.util.List;

public class JdbcAuditLog implements me.tiaggy.braqit.domain.port.AuditLog {

    private static final Logger log = LoggerFactory.getLogger(JdbcAuditLog.class);

    private final DataSource ds;

    public JdbcAuditLog(DataSource ds) {
        this.ds = ds;
    }

    public void record(Long userId, String action, String entity, Long entityId, String details) {
        try (Connection c = ds.getConnection();
             PreparedStatement ps = c.prepareStatement(
                     "INSERT INTO audit_log(user_id, action, entity, entity_id, details) VALUES (?, ?, ?, ?, ?)")) {
            if (userId == null) ps.setNull(1, Types.BIGINT); else ps.setLong(1, userId);
            ps.setString(2, action);
            ps.setString(3, entity);
            if (entityId == null) ps.setNull(4, Types.BIGINT); else ps.setLong(4, entityId);
            ps.setString(5, details);
            ps.executeUpdate();
        } catch (SQLException e) {
            log.error("audit insert failed", e);
        }
    }

    public List<AuditEntry> findRecent(int limit) {
        // Authentication events are still recorded (and live in the slf4j log
        // file) for security forensics, but they're noise in the activity tab.
        try (Connection c = ds.getConnection();
             PreparedStatement ps = c.prepareStatement(
                     "SELECT a.id, a.ts, a.user_id, u.username, a.action, a.entity, a.entity_id, a.details " +
                             "FROM audit_log a LEFT JOIN users u ON a.user_id = u.id " +
                             "WHERE a.action NOT IN ('LOGIN','LOGOUT','LOGIN_FAILED','GUEST_LOGIN') " +
                             "ORDER BY a.id DESC LIMIT ?")) {
            ps.setInt(1, limit);
            try (ResultSet rs = ps.executeQuery()) {
                List<AuditEntry> out = new ArrayList<>();
                while (rs.next()) {
                    out.add(AuditEntry.builder()
                            .id(rs.getLong("id"))
                            .timestamp(SqlDates.getTs(rs, "ts"))
                            .userId(rs.getObject("user_id") == null ? null : rs.getLong("user_id"))
                            .username(rs.getString("username"))
                            .action(rs.getString("action"))
                            .entity(rs.getString("entity"))
                            .entityId(rs.getObject("entity_id") == null ? null : rs.getLong("entity_id"))
                            .details(rs.getString("details"))
                            .build());
                }
                return out;
            }
        } catch (SQLException e) {
            log.error("findRecent failed", e);
            throw new RuntimeException(e);
        }
    }
}
