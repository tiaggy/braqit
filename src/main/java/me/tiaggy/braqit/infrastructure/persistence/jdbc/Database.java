package me.tiaggy.braqit.infrastructure.persistence.jdbc;

import com.zaxxer.hikari.HikariConfig;
import com.zaxxer.hikari.HikariDataSource;
import me.tiaggy.braqit.domain.port.PasswordHasher;
import me.tiaggy.braqit.domain.security.PasswordGenerator;
import me.tiaggy.braqit.infrastructure.security.Sha256PasswordHasher;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;

import javax.sql.DataSource;
import java.io.BufferedReader;
import java.io.IOException;
import java.io.InputStream;
import java.io.InputStreamReader;
import java.nio.charset.StandardCharsets;
import java.sql.Connection;
import java.sql.PreparedStatement;
import java.sql.ResultSet;
import java.sql.SQLException;
import java.sql.Statement;
import java.sql.Types;
import java.util.HashSet;
import java.util.Set;
import java.util.stream.Collectors;

public final class Database {

    private static final Logger log = LoggerFactory.getLogger(Database.class);

    private static volatile HikariDataSource dataSource;

    private Database() {}

    public static synchronized DataSource dataSource() {
        if (dataSource == null) {
            String url  = envOrDefault("BRAQIT_DB_URL",  "jdbc:postgresql://localhost:5432/braqit");
            String user = envOrDefault("BRAQIT_DB_USER", "braqit");
            String pass = envOrDefault("BRAQIT_DB_PASSWORD", "braqit");
            int poolSize = parseInt(envOrDefault("BRAQIT_DB_POOL_SIZE", "10"), 10);

            HikariConfig cfg = new HikariConfig();
            cfg.setJdbcUrl(url);
            cfg.setUsername(user);
            cfg.setPassword(pass);
            cfg.setMaximumPoolSize(poolSize);
            cfg.setPoolName("braqit-pg");
            cfg.setAutoCommit(true);
            cfg.addDataSourceProperty("ApplicationName", "BraqIT");
            log.info("Connecting to {} as {} (pool={})", url, user, poolSize);
            dataSource = new HikariDataSource(cfg);
        }
        return dataSource;
    }

    public static void init() {
        try (Connection c = dataSource().getConnection(); Statement st = c.createStatement()) {
            String schema = readResource("/db/schema.sql");
            for (String stmt : splitStatements(schema)) {
                st.execute(stmt);
            }
            seedIfEmpty(c);
        } catch (SQLException | IOException e) {
            log.error("Database init failed", e);
            throw new RuntimeException(e);
        }
    }

    private static java.util.List<String> splitStatements(String sql) {
        java.util.List<String> out = new java.util.ArrayList<>();
        for (String s : sql.split(";")) {
            String t = s.trim();
            if (!t.isEmpty()) out.add(t);
        }
        return out;
    }

    private static void seedIfEmpty(Connection c) throws SQLException, IOException {
        try (PreparedStatement ps = c.prepareStatement("SELECT COUNT(*) FROM players");
             ResultSet rs = ps.executeQuery()) {
            if (rs.next() && rs.getInt(1) > 0) return;
        }
        String seed = readResource("/db/seed.sql");
        try (Statement st = c.createStatement()) {
            for (String stmt : splitStatements(seed)) st.execute(stmt);
        }
        seedDefaultUsers(c);
    }

    private static void seedDefaultUsers(Connection c) throws SQLException {
        PasswordHasher hasher = new Sha256PasswordHasher();
        String insertSql = "INSERT INTO users(username, password_hash, salt, role, locale, player_id, "
                + "must_change_password, initial_password_plaintext) VALUES (?, ?, ?, ?, ?, ?, ?, ?)";

        Set<String> taken = new HashSet<>();

        try (PreparedStatement ps = c.prepareStatement(insertSql)) {
            insertUser(ps, "admin",   hasher.hash("password"), "ORGANIZER", "sk", null, false, null);
            insertUser(ps, "referee", hasher.hash("password"), "REFEREE",   "en", null, false, null);
        }
        taken.add("admin");
        taken.add("referee");

        String[] extraReferees = {
                "Jana Kováčová",
                "Peter Novák",
                "Martin Horák",
                "Eva Balážová"
        };
        try (PreparedStatement ps = c.prepareStatement(insertSql)) {
            for (String displayName : extraReferees) {
                String username = uniqueUsername(displayName, taken);
                taken.add(username);
                String code = PasswordGenerator.generate();
                insertUser(ps, username, hasher.hash(code), "REFEREE", "sk", null, true, code);
            }
        }

        long refereeUserId;
        try (PreparedStatement ps = c.prepareStatement("SELECT id FROM users WHERE username = ?")) {
            ps.setString(1, "referee");
            try (ResultSet rs = ps.executeQuery()) {
                refereeUserId = rs.next() ? rs.getLong(1) : -1L;
            }
        }
        if (refereeUserId > 0) {
            try (PreparedStatement ps = c.prepareStatement(
                    "INSERT INTO tournament_referees(tournament_id, user_id) VALUES (?, ?) "
                    + "ON CONFLICT DO NOTHING")) {
                ps.setLong(1, 1L);
                ps.setLong(2, refereeUserId);
                ps.executeUpdate();
            }
        }

        int playerAccounts = 0;
        try (PreparedStatement sel = c.prepareStatement("SELECT id, full_name FROM players ORDER BY id");
             ResultSet rs = sel.executeQuery();
             PreparedStatement ins = c.prepareStatement(insertSql)) {
            while (rs.next()) {
                long pid = rs.getLong("id");
                String username = uniqueUsername(rs.getString("full_name"), taken);
                taken.add(username);
                String code = PasswordGenerator.generate();
                insertUser(ins, username, hasher.hash(code), "PLAYER", "sk", pid, true, code);
                playerAccounts++;
            }
        }
    }

    private static String uniqueUsername(String fullName, Set<String> taken) {
        String base = fullName == null ? "player" : stripAccents(fullName).toLowerCase()
                .replaceAll("[^a-z0-9]+", ".")
                .replaceAll("^\\.+|\\.+$", "");
        if (base.isBlank()) base = "player";
        if (!taken.contains(base)) return base;
        int n = 2;
        while (taken.contains(base + n)) n++;
        return base + n;
    }

    private static void insertUser(PreparedStatement ps, String username, PasswordHasher.Hashed h,
                                   String role, String locale, Long playerId,
                                   boolean mustChange, String initialPlaintext) throws SQLException {
        ps.setString(1, username);
        ps.setString(2, h.hash());
        ps.setString(3, h.salt());
        ps.setString(4, role);
        ps.setString(5, locale);
        if (playerId == null) ps.setNull(6, Types.BIGINT); else ps.setLong(6, playerId);
        ps.setBoolean(7, mustChange);
        ps.setString(8, initialPlaintext);
        ps.executeUpdate();
    }

    private static String readResource(String path) throws IOException {
        try (InputStream is = Database.class.getResourceAsStream(path)) {
            if (is == null) throw new IOException("Resource not found: " + path);
            try (BufferedReader r = new BufferedReader(new InputStreamReader(is, StandardCharsets.UTF_8))) {
                return r.lines().collect(Collectors.joining("\n"));
            }
        }
    }

    private static String stripAccents(String s) {
        return java.text.Normalizer.normalize(s, java.text.Normalizer.Form.NFD)
                .replaceAll("\\p{InCombiningDiacriticalMarks}+", "");
    }

    private static String envOrDefault(String key, String def) {
        String v = System.getenv(key);
        return (v == null || v.isBlank()) ? def : v;
    }

    private static int parseInt(String s, int def) {
        try { return Integer.parseInt(s); } catch (NumberFormatException e) { return def; }
    }
}
