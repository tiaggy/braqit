package me.tiaggy.braqit.infrastructure.config;

import lombok.Getter;
import me.tiaggy.braqit.domain.port.AuditLog;
import me.tiaggy.braqit.domain.port.EventBus;
import me.tiaggy.braqit.domain.port.MatchRepository;
import me.tiaggy.braqit.domain.port.ObjectionRepository;
import me.tiaggy.braqit.domain.port.PasswordHasher;
import me.tiaggy.braqit.domain.port.PlayerRepository;
import me.tiaggy.braqit.domain.port.RegistrationRepository;
import me.tiaggy.braqit.domain.port.RosterImporter;
import me.tiaggy.braqit.domain.port.TournamentExporter;
import me.tiaggy.braqit.domain.port.TournamentRefereeRepository;
import me.tiaggy.braqit.domain.port.TournamentRepository;
import me.tiaggy.braqit.domain.port.UserRepository;
import me.tiaggy.braqit.domain.service.StandingsCalculator;
import me.tiaggy.braqit.domain.usecase.AuditQueryUseCase;
import me.tiaggy.braqit.domain.usecase.AuthenticationUseCase;
import me.tiaggy.braqit.domain.usecase.ChangePasswordUseCase;
import me.tiaggy.braqit.domain.usecase.ObjectionUseCase;
import me.tiaggy.braqit.domain.usecase.PlayerUseCase;
import me.tiaggy.braqit.domain.usecase.RefereeUseCase;
import me.tiaggy.braqit.domain.usecase.ScoringUseCase;
import me.tiaggy.braqit.domain.usecase.TournamentUseCase;
import me.tiaggy.braqit.infrastructure.messaging.AuditEventLogger;
import me.tiaggy.braqit.infrastructure.messaging.BracketAdvancer;
import me.tiaggy.braqit.infrastructure.messaging.InMemoryEventBus;
import me.tiaggy.braqit.infrastructure.persistence.jdbc.Database;
import me.tiaggy.braqit.infrastructure.persistence.jdbc.JdbcAuditLog;
import me.tiaggy.braqit.infrastructure.persistence.jdbc.JdbcMatchRepository;
import me.tiaggy.braqit.infrastructure.persistence.jdbc.JdbcObjectionRepository;
import me.tiaggy.braqit.infrastructure.persistence.jdbc.JdbcPlayerRepository;
import me.tiaggy.braqit.infrastructure.persistence.jdbc.JdbcRegistrationRepository;
import me.tiaggy.braqit.infrastructure.persistence.jdbc.JdbcTournamentRefereeRepository;
import me.tiaggy.braqit.infrastructure.persistence.jdbc.JdbcTournamentRepository;
import me.tiaggy.braqit.infrastructure.persistence.jdbc.JdbcUserRepository;
import me.tiaggy.braqit.infrastructure.security.Sha256PasswordHasher;
import me.tiaggy.braqit.infrastructure.xml.DomRosterImporter;
import me.tiaggy.braqit.infrastructure.xml.DomTournamentExporter;

import javax.sql.DataSource;

@Getter
public final class AppContext {

    private final UserRepository userRepository;
    private final PlayerRepository playerRepository;
    private final TournamentRepository tournamentRepository;
    private final RegistrationRepository registrationRepository;
    private final MatchRepository matchRepository;
    private final AuditLog auditLog;
    private final ObjectionRepository objectionRepository;
    private final TournamentRefereeRepository tournamentRefereeRepository;
    private final PasswordHasher passwordHasher;
    private final EventBus eventBus;
    private final RosterImporter rosterImporter;
    private final TournamentExporter tournamentExporter;

    private final StandingsCalculator standingsCalculator;

    private final AuthenticationUseCase authentication;
    private final TournamentUseCase tournaments;
    private final ScoringUseCase scoring;
    private final PlayerUseCase players;
    private final AuditQueryUseCase auditQuery;
    private final ChangePasswordUseCase changePassword;
    private final ObjectionUseCase objections;
    private final RefereeUseCase referees;

    public AppContext() {
        DataSource ds = Database.dataSource();

        this.userRepository              = new JdbcUserRepository(ds);
        this.playerRepository            = new JdbcPlayerRepository(ds);
        this.tournamentRepository        = new JdbcTournamentRepository(ds);
        this.registrationRepository      = new JdbcRegistrationRepository(ds);
        this.matchRepository             = new JdbcMatchRepository(ds);
        this.auditLog                    = new JdbcAuditLog(ds);
        this.objectionRepository         = new JdbcObjectionRepository(ds);
        this.tournamentRefereeRepository = new JdbcTournamentRefereeRepository(ds);
        this.passwordHasher              = new Sha256PasswordHasher();
        this.eventBus                    = new InMemoryEventBus();

        this.standingsCalculator = new StandingsCalculator();

        this.players        = new PlayerUseCase(playerRepository, matchRepository, userRepository, passwordHasher);
        this.authentication = new AuthenticationUseCase(userRepository, passwordHasher, auditLog);
        this.tournaments    = new TournamentUseCase(tournamentRepository, playerRepository, registrationRepository, matchRepository, auditLog, standingsCalculator, tournamentRefereeRepository, userRepository);
        this.scoring        = new ScoringUseCase(matchRepository, tournamentRefereeRepository, eventBus);
        this.auditQuery     = new AuditQueryUseCase(auditLog);
        this.changePassword = new ChangePasswordUseCase(userRepository, passwordHasher, auditLog);
        this.objections     = new ObjectionUseCase(objectionRepository, matchRepository, eventBus);
        this.referees       = new RefereeUseCase(userRepository, passwordHasher, auditLog);

        this.rosterImporter     = new DomRosterImporter(playerRepository, players);
        this.tournamentExporter = new DomTournamentExporter(
                tournamentRepository, playerRepository, registrationRepository, matchRepository);

        new BracketAdvancer(tournamentRepository, matchRepository, auditLog).register(eventBus);
        new AuditEventLogger(auditLog).register(eventBus);
    }
}
