package me.tiaggy.braqit.domain.port;

import me.tiaggy.braqit.domain.model.User;
import me.tiaggy.braqit.domain.model.enums.Role;

import java.util.List;
import java.util.Optional;

public interface UserRepository {
    Optional<User> findByUsername(String username);
    Optional<User> findById(long id);
    Optional<User> findByPlayerId(long playerId);
    List<User> findAll();
    List<User> findByRole(Role role);

    long insert(User u);
    void changePassword(long userId, String passwordHash, String salt);
    void delete(long userId);
}
