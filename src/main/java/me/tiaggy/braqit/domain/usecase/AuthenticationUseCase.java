package me.tiaggy.braqit.domain.usecase;

import me.tiaggy.braqit.domain.i18n.I18n;
import me.tiaggy.braqit.domain.model.User;
import me.tiaggy.braqit.domain.model.enums.Role;
import me.tiaggy.braqit.domain.port.AuditLog;
import me.tiaggy.braqit.domain.port.PasswordHasher;
import me.tiaggy.braqit.domain.port.UserRepository;
import me.tiaggy.braqit.domain.session.Session;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;

import java.util.Optional;

public class AuthenticationUseCase {

    private static final Logger log = LoggerFactory.getLogger(AuthenticationUseCase.class);

    private final UserRepository users;
    private final PasswordHasher hasher;
    private final AuditLog audit;

    public AuthenticationUseCase(UserRepository users, PasswordHasher hasher, AuditLog audit) {
        this.users = users;
        this.hasher = hasher;
        this.audit = audit;
    }

    public Optional<User> login(String username, String password) {
        if (username == null || username.isBlank() || password == null) {
            log.warn("Login attempt with empty credentials");
            return Optional.empty();
        }
        Optional<User> userOpt = users.findByUsername(username.trim());
        if (userOpt.isEmpty()) {
            log.warn("Login: unknown user {}", username);
            audit.record(null, "LOGIN_FAILED", "User", null, "Unknown username: " + username);
            return Optional.empty();
        }
        User u = userOpt.get();
        if (!hasher.verify(password, u.getPasswordHash(), u.getSalt())) {
            log.warn("Login: bad password for user {}", username);
            audit.record(u.getId(), "LOGIN_FAILED", "User", u.getId(), "Bad password");
            return Optional.empty();
        }
        Session.set(u);
        audit.record(u.getId(), "LOGIN", "User", u.getId(), "Successful login");
        return Optional.of(u);
    }

    public void logout() {
        User u = Session.get();
        if (u != null) {
            audit.record(u.getId(), "LOGOUT", "User", u.getId(), null);
        }
        Session.clear();
    }

    public User loginAsGuest() {
        User guest = User.builder()
                .id(null)
                .username("guest")
                .role(Role.GUEST)
                .locale(I18n.getLocale().getLanguage())
                .build();
        Session.set(guest);
        audit.record(null, "GUEST_LOGIN", "User", null, "Guest session started");
        return guest;
    }

    public User loginAs(long userId) {
        User u = users.findById(userId)
                .orElseThrow(() -> new IllegalArgumentException("No user " + userId));
        User actor = Session.get();
        Long actorId = actor == null ? null : actor.getId();
        Session.set(u);
        audit.record(actorId, "IMPERSONATE", "User", u.getId(),
                "Switched session to " + u.getUsername());
        return u;
    }
}
