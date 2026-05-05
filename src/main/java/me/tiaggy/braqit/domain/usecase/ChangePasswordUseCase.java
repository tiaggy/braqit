package me.tiaggy.braqit.domain.usecase;

import me.tiaggy.braqit.domain.model.User;
import me.tiaggy.braqit.domain.port.AuditLog;
import me.tiaggy.braqit.domain.port.PasswordHasher;
import me.tiaggy.braqit.domain.port.UserRepository;

public class ChangePasswordUseCase {

    private final UserRepository users;
    private final PasswordHasher hasher;
    private final AuditLog audit;

    public ChangePasswordUseCase(UserRepository users, PasswordHasher hasher, AuditLog audit) {
        this.users = users;
        this.hasher = hasher;
        this.audit = audit;
    }

    public void changeOwn(long userId, String currentPlain, String newPlain) {
        validateNewPassword(newPlain);
        User u = users.findById(userId).orElseThrow(() -> new IllegalArgumentException("No user " + userId));
        if (!hasher.verify(currentPlain, u.getPasswordHash(), u.getSalt())) {
            throw new IllegalArgumentException("Current password is incorrect");
        }
        applyChange(u, newPlain, "CHANGE_PASSWORD");
    }

    public void changeForced(long userId, String newPlain) {
        validateNewPassword(newPlain);
        User u = users.findById(userId).orElseThrow(() -> new IllegalArgumentException("No user " + userId));
        applyChange(u, newPlain, "CHANGE_PASSWORD_FORCED");
    }

    private void applyChange(User u, String newPlain, String action) {
        PasswordHasher.Hashed h = hasher.hash(newPlain);
        users.changePassword(u.getId(), h.hash(), h.salt());
        audit.record(u.getId(), action, "User", u.getId(), null);
    }

    private void validateNewPassword(String pw) {
        if (pw == null || pw.length() < 6) {
            throw new IllegalArgumentException("Password must be at least 6 characters");
        }
    }
}
