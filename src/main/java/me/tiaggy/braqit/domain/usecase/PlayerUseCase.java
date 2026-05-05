package me.tiaggy.braqit.domain.usecase;

import me.tiaggy.braqit.domain.model.Match;
import me.tiaggy.braqit.domain.model.Player;
import me.tiaggy.braqit.domain.model.User;
import me.tiaggy.braqit.domain.model.enums.Role;
import me.tiaggy.braqit.domain.port.MatchRepository;
import me.tiaggy.braqit.domain.port.PasswordHasher;
import me.tiaggy.braqit.domain.port.PlayerRepository;
import me.tiaggy.braqit.domain.port.UserRepository;
import me.tiaggy.braqit.domain.security.PasswordGenerator;

import java.util.List;
import java.util.Optional;

public class PlayerUseCase {

    private final PlayerRepository players;
    private final MatchRepository matches;
    private final UserRepository users;
    private final PasswordHasher hasher;

    public PlayerUseCase(PlayerRepository players, MatchRepository matches,
                         UserRepository users, PasswordHasher hasher) {
        this.players = players;
        this.matches = matches;
        this.users = users;
        this.hasher = hasher;
    }

    public List<Player> findAll()                  { return players.findAll(); }
    public Optional<Player> findById(long id)      { return players.findById(id); }

    public long save(Player p) {
        if (p.getId() == null) {
            long id = players.insert(p);
            p.setId(id);
            createUserAccountFor(p);
            return id;
        }
        players.update(p);
        return p.getId();
    }

    public void delete(long id) { players.delete(id); }

    public List<Match> matchHistory(long playerId) { return matches.findByPlayer(playerId); }

    public Optional<User> findUserForPlayer(long playerId) {
        return users.findByPlayerId(playerId);
    }

    public User createUserAccountFor(Player p) {
        if (p.getId() == null) throw new IllegalStateException("Player must be persisted before creating a user");
        Optional<User> existing = users.findByPlayerId(p.getId());
        if (existing.isPresent()) return existing.get();

        String plaintext = PasswordGenerator.generate();
        PasswordHasher.Hashed h = hasher.hash(plaintext);
        String username = uniqueUsername(p);

        User u = User.builder()
                .username(username)
                .passwordHash(h.hash())
                .salt(h.salt())
                .role(Role.PLAYER)
                .locale("sk")
                .playerId(p.getId())
                .mustChangePassword(true)
                .initialPasswordPlaintext(plaintext)
                .build();
        long id = users.insert(u);
        u.setId(id);
        return u;
    }

    private String uniqueUsername(Player p) {
        String base = p.getFullName() == null ? "player" : p.getFullName();
        base = java.text.Normalizer.normalize(base, java.text.Normalizer.Form.NFD)
                .replaceAll("\\p{InCombiningDiacriticalMarks}+", "")
                .toLowerCase()
                .replaceAll("[^a-z0-9]+", ".")
                .replaceAll("^\\.|\\.$", "");
        if (base.isBlank()) base = "player";
        if (users.findByUsername(base).isEmpty()) return base;
        int n = 2;
        while (users.findByUsername(base + n).isPresent()) n++;
        return base + n;
    }
}
