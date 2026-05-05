package me.tiaggy.braqit.domain.usecase;

import me.tiaggy.braqit.domain.model.User;
import me.tiaggy.braqit.domain.model.enums.Role;
import me.tiaggy.braqit.domain.port.AuditLog;
import me.tiaggy.braqit.domain.port.PasswordHasher;
import me.tiaggy.braqit.domain.port.UserRepository;
import me.tiaggy.braqit.domain.security.PasswordGenerator;
import me.tiaggy.braqit.domain.session.Session;

import java.util.List;
import java.util.Optional;

public class RefereeUseCase {

    private final UserRepository users;
    private final PasswordHasher hasher;
    private final AuditLog audit;

    public RefereeUseCase(UserRepository users, PasswordHasher hasher, AuditLog audit) {
        this.users = users;
        this.hasher = hasher;
        this.audit = audit;
    }

    public List<User> findAll() {
        return users.findByRole(Role.REFEREE);
    }

    public User create(String displayName) {
        if (displayName == null || displayName.isBlank()) {
            throw new IllegalArgumentException("Name is required");
        }
        String username = uniqueUsername(displayName);
        String plaintext = PasswordGenerator.generate();
        PasswordHasher.Hashed h = hasher.hash(plaintext);
        User u = User.builder()
                .username(username)
                .passwordHash(h.hash())
                .salt(h.salt())
                .role(Role.REFEREE)
                .locale("sk")
                .mustChangePassword(true)
                .initialPasswordPlaintext(plaintext)
                .build();
        long id = users.insert(u);
        u.setId(id);
        audit.record(currentUserId(), "CREATE", "User", id, "Referee " + username);
        return u;
    }

    public void delete(long userId) {
        Optional<User> u = users.findById(userId);
        if (u.isEmpty() || u.get().getRole() != Role.REFEREE) return;
        users.delete(userId);
        audit.record(currentUserId(), "DELETE", "User", userId, "Referee " + u.get().getUsername());
    }

    private String uniqueUsername(String displayName) {
        String base = displayName.toLowerCase()
                .replaceAll("[^a-z0-9]+", ".")
                .replaceAll("^\\.+|\\.+$", "");
        if (base.isBlank()) base = "referee";
        if (users.findByUsername(base).isEmpty()) return base;
        int n = 2;
        while (users.findByUsername(base + n).isPresent()) n++;
        return base + n;
    }

    private Long currentUserId() {
        return Session.get() == null ? null : Session.get().getId();
    }
}
