package me.tiaggy.braqit.domain.usecase;

import me.tiaggy.braqit.domain.model.Match;
import me.tiaggy.braqit.domain.model.Player;
import me.tiaggy.braqit.domain.model.PlayerStanding;
import me.tiaggy.braqit.domain.model.Registration;
import me.tiaggy.braqit.domain.model.Tournament;
import me.tiaggy.braqit.domain.model.User;
import me.tiaggy.braqit.domain.model.enums.Role;
import me.tiaggy.braqit.domain.model.enums.TournamentStatus;
import me.tiaggy.braqit.domain.port.AuditLog;
import me.tiaggy.braqit.domain.port.MatchRepository;
import me.tiaggy.braqit.domain.port.PlayerRepository;
import me.tiaggy.braqit.domain.port.RegistrationRepository;
import me.tiaggy.braqit.domain.port.TournamentRefereeRepository;
import me.tiaggy.braqit.domain.port.TournamentRepository;
import me.tiaggy.braqit.domain.port.UserRepository;
import me.tiaggy.braqit.domain.service.StandingsCalculator;
import me.tiaggy.braqit.domain.service.bracket.BracketEngine;
import me.tiaggy.braqit.domain.service.bracket.BracketStrategy;
import me.tiaggy.braqit.domain.session.Session;

import java.util.ArrayList;
import java.util.Comparator;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.NavigableMap;
import java.util.Objects;
import java.util.TreeMap;

public class TournamentUseCase {

    private final TournamentRepository tournaments;
    private final PlayerRepository players;
    private final RegistrationRepository registrations;
    private final MatchRepository matches;
    private final AuditLog audit;
    private final StandingsCalculator standings;
    private final TournamentRefereeRepository referees;
    private final UserRepository users;

    public TournamentUseCase(TournamentRepository tournaments,
                              PlayerRepository players,
                              RegistrationRepository registrations,
                              MatchRepository matches,
                              AuditLog audit,
                              StandingsCalculator standings,
                              TournamentRefereeRepository referees,
                              UserRepository users) {
        this.tournaments = tournaments;
        this.players = players;
        this.registrations = registrations;
        this.matches = matches;
        this.audit = audit;
        this.standings = standings;
        this.referees = referees;
        this.users = users;
    }

    public List<Tournament> findAll() {
        return tournaments.findAll();
    }

    public List<Tournament> findVisibleFor(User caller) {
        List<Tournament> all = tournaments.findAll();
        if (caller != null && caller.getRole() == Role.ORGANIZER) return all;
        return all.stream()
                .filter(t -> t.getStatus() != TournamentStatus.DRAFT)
                .collect(java.util.stream.Collectors.toList());
    }

    public Tournament findById(long id) {
        return tournaments.findById(id).orElseThrow(() -> new IllegalArgumentException("No tournament " + id));
    }

    public long createOrUpdate(Tournament t) {
        if (t.getId() == null) {
            long id = tournaments.insert(t);
            audit.record(currentUserId(), "CREATE", "Tournament", id, "Created " + t.getName());
            return id;
        }
        tournaments.update(t);
        audit.record(currentUserId(), "UPDATE", "Tournament", t.getId(), "Updated " + t.getName());
        return t.getId();
    }

    public void updateStatus(long id, TournamentStatus newStatus) {
        tournaments.updateStatus(id, newStatus);
        audit.record(currentUserId(), "STATUS_CHANGE", "Tournament", id, "→ " + newStatus.name());
    }

    public void delete(long id) {
        Tournament t = tournaments.findById(id).orElse(null);
        String name = t == null ? ("#" + id) : t.getName();
        tournaments.delete(id);
        audit.record(currentUserId(), "DELETE", "Tournament", id, "Deleted " + name);
    }

    public List<Player> registeredPlayers(long tournamentId) {
        List<Registration> regs = registrations.findByTournament(tournamentId);
        Map<Long, Integer> seedById = new HashMap<>();
        for (Registration r : regs) seedById.put(r.getPlayerId(), r.getSeed() == null ? Integer.MAX_VALUE : r.getSeed());
        List<Player> all = new ArrayList<>();
        for (Registration r : regs) {
            players.findById(r.getPlayerId()).ifPresent(all::add);
        }
        all.sort(Comparator.comparingInt(p -> seedById.getOrDefault(p.getId(), Integer.MAX_VALUE)));
        return all;
    }

    public void register(long tournamentId, long playerId, Integer seed) {
        registrations.insert(Registration.builder()
                .tournamentId(tournamentId)
                .playerId(playerId)
                .seed(seed)
                .build());
        audit.record(currentUserId(), "REGISTER", "Tournament", tournamentId, "player " + playerId + " seed " + seed);
    }

    public void unregister(long tournamentId, long playerId) {
        registrations.delete(tournamentId, playerId);
        audit.record(currentUserId(), "UNREGISTER", "Tournament", tournamentId, "player " + playerId);
    }

    public void selfRegister(long tournamentId, long playerId) {
        Tournament t = findById(tournamentId);
        if (t.getStatus() != TournamentStatus.REGISTRATION) {
            throw new IllegalStateException("Self-registration is only open while the tournament is in REGISTRATION");
        }
        boolean alreadyIn = registrations.findByTournament(tournamentId).stream()
                .anyMatch(r -> r.getPlayerId() == playerId);
        if (alreadyIn) {
            throw new IllegalStateException("You are already registered to this tournament");
        }
        int seed = registrations.findByTournament(tournamentId).size() + 1;
        registrations.insert(Registration.builder()
                .tournamentId(tournamentId)
                .playerId(playerId)
                .seed(seed)
                .build());
        audit.record(currentUserId(), "SELF_REGISTER", "Tournament", tournamentId, "player " + playerId);
    }

    public int generateMatches(long tournamentId) {
        Tournament t = findById(tournamentId);
        List<Player> seeded = registeredPlayers(tournamentId);
        if (seeded.size() < 2) throw new IllegalStateException("Need at least 2 players");

        matches.deleteByTournamentNonCompleted(tournamentId);

        BracketStrategy strategy = BracketEngine.of(t.getFormat());
        List<Match> generated = strategy.generate(tournamentId, seeded);
        for (Match m : generated) matches.insert(m);

        if (t.getStatus() == TournamentStatus.DRAFT || t.getStatus() == TournamentStatus.REGISTRATION) {
            tournaments.updateStatus(tournamentId, TournamentStatus.IN_PROGRESS);
        }
        audit.record(currentUserId(), "GENERATE", "Tournament", tournamentId, "Generated " + generated.size() + " matches");
        return generated.size();
    }

    public NavigableMap<Integer, List<Match>> matchesByRound(long tournamentId) {
        NavigableMap<Integer, List<Match>> byRound = new TreeMap<>();
        for (Match m : matches.findByTournament(tournamentId)) {
            byRound.computeIfAbsent(m.getRoundNumber(), k -> new ArrayList<>()).add(m);
        }
        return byRound;
    }

    public List<PlayerStanding> standings(long tournamentId) {
        Tournament t = findById(tournamentId);
        List<Player> regs = registeredPlayers(tournamentId);
        List<Match> all = matches.findByTournament(tournamentId);
        return standings.calculate(t, regs, all);
    }

    public void assignReferee(long tournamentId, long userId) {
        referees.assign(tournamentId, userId);
        audit.record(currentUserId(), "ASSIGN_REFEREE", "Tournament", tournamentId, "user " + userId);
    }

    public void unassignReferee(long tournamentId, long userId) {
        referees.unassign(tournamentId, userId);
        audit.record(currentUserId(), "UNASSIGN_REFEREE", "Tournament", tournamentId, "user " + userId);
    }

    public List<User> listAssignedReferees(long tournamentId) {
        return referees.findRefereeUserIds(tournamentId).stream()
                .map(id -> users.findById(id).orElse(null))
                .filter(Objects::nonNull)
                .toList();
    }

    public List<User> listAvailableReferees() {
        return users.findByRole(Role.REFEREE);
    }

    public boolean isAssignedReferee(long tournamentId, long userId) {
        return referees.isAssigned(tournamentId, userId);
    }

    private Long currentUserId() {
        return Session.get() == null ? null : Session.get().getId();
    }
}
