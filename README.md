# BraqIT — Tournament Manager

Solo VAVA project at STU FIIT — a multi-layered desktop application for running
chess / football / tennis tournaments end-to-end (registration → bracket →
scoring → standings → objections). Architecture: **Onion / Hexagonal**, three
top-level packages (`presentation`, `domain`, `infrastructure`).

## Quick start

### Requirements

- **Java 21** (or newer)
- **Maven 3.9+** (a local copy lives at `../tools/maven/`)
- **Docker Desktop** (for the Postgres container)

### Start Postgres

```bat
scripts\postgres-start.bat
```

This runs `postgres:16-alpine` as container `braqit-pg` on port 5432
(override with `set BRAQIT_PG_PORT=15432` first), with database / user /
password all set to `braqit`. Data lives in the named volume
`braqit-pgdata`. Use `scripts\postgres-stop.bat` to stop and
`scripts\postgres-reset.bat` to wipe the volume after a schema change.

### Build

```bash
mvn clean package
```

Produces a runnable fat JAR at `target/BraqIT-1.0.0.jar` containing all
dependencies. First run applies `schema.sql` to the empty Postgres database
and seeds 2 staff users (`admin` / `referee`), 4 extra referees with
auto-generated first-login codes, 13 chess players (each with their own
code), and 2 demo tournaments. `logs/tournament.log` is written beside the
JAR.

### Run

```bash
java -jar target/BraqIT-1.0.0.jar
```

The app reads its DB connection from environment (defaults match the docker
container above):

| Env var               | Default                                     |
|-----------------------|---------------------------------------------|
| `BRAQIT_DB_URL`       | `jdbc:postgresql://localhost:5432/braqit`   |
| `BRAQIT_DB_USER`      | `braqit`                                    |
| `BRAQIT_DB_PASSWORD`  | `braqit`                                    |
| `BRAQIT_DB_POOL_SIZE` | `10`                                        |

To run multiple BraqIT instances against the same Postgres (the live-refresh
feature shines here), just launch the JAR more than once — the HikariCP pool
handles connection multiplexing per JVM and Postgres handles the multi-client
concurrency.

### Default credentials

| Username       | Role      | Password                                       |
|----------------|-----------|------------------------------------------------|
| `admin`        | Organizer | `password`                                     |
| `referee`      | Referee   | `password`                                     |
| 4 extra referees | Referee | random codes, see Settings → Referees          |
| 13 players     | Player    | random codes, see Settings → Players           |

A "Continue as guest" link on the login screen opens the app with the **Guest**
role — read-only access, no password required, no DRAFT tournaments visible.

Players' first-login codes are visible to the organizer in
**Settings → Players** until the player signs in for the first time, at which
point a forced password-change dialog wipes the plaintext code from the
database.

## Source layout

```
me.tiaggy.braqit/
├── App.java                              composition root entry: builds AppContext + LoginFrame
│
├── presentation/                         SWING UI — depends ONLY on domain
│   ├── login/      LoginFrame
│   ├── main/       MainFrame, HeaderBar, Sidebar, EmptyStatePanel
│   ├── tournament/ TournamentDetailPanel, TournamentEditPanel
│   ├── score/      ScoreEntryDialog
│   ├── objection/  ObjectionDialog, ResolveObjectionDialog
│   ├── auth/       ChangePasswordDialog (FORCED + SELF modes)
│   ├── settings/   SettingsDialog + General/Players/Referees/Activity tabs
│   └── components/ BracketView, StatusBadge
│
├── domain/                               PURE — depends only on JDK + Lombok
│   ├── model/                            anemic POJOs + enums
│   │   └── enums/  Role(GUEST/PLAYER/REFEREE/ORGANIZER), Format, Sport,
│   │               MatchStatus, TournamentStatus, ObjectionStatus
│   ├── port/                             INTERFACES implemented by infrastructure
│   │   ├── *Repository (User, Player, Tournament, Registration, Match,
│   │   │   Objection, TournamentReferee)
│   │   ├── PasswordHasher
│   │   ├── RosterImporter, TournamentExporter
│   │   ├── EventBus, AuditLog
│   ├── service/
│   │   ├── bracket/  BracketStrategy + 2 impls + BracketEngine (registry)
│   │   ├── sport/    SportRules + 3 impls + Registry  (second strategy axis)
│   │   └── StandingsCalculator
│   ├── usecase/                          application services (orchestrators)
│   │   ├── AuthenticationUseCase         login / logout / loginAsGuest / loginAs
│   │   ├── TournamentUseCase             CRUD + register + generate + assign-referee
│   │   ├── ScoringUseCase                publishes MatchScoreEvent
│   │   ├── ObjectionUseCase              submit/resolve, publishes ObjectionEvent
│   │   ├── ChangePasswordUseCase         changeOwn + changeForced
│   │   ├── PlayerUseCase                 CRUD + auto-create user account
│   │   ├── RefereeUseCase                CRUD over REFEREE-role users
│   │   └── AuditQueryUseCase
│   ├── event/                            DomainEvent + MatchScoreEvent + ObjectionEvent
│   ├── security/                         PasswordGenerator (no-confusable codes)
│   ├── i18n/       I18n
│   ├── session/    Session
│   └── validation/ Validators
│
└── infrastructure/                       ADAPTERS — implements domain ports
    ├── persistence/jdbc/
    │   ├── Database         HikariCP pool + schema bootstrap + seeding
    │   ├── Jdbc*Repository  (7 — implement domain.port.*Repository, take DataSource)
    │   ├── JdbcAuditLog
    │   └── SqlDates         java.time ↔ TIMESTAMPTZ / DATE helpers
    ├── xml/
    │   ├── DomRosterImporter        implements RosterImporter (XXE-hardened)
    │   └── DomTournamentExporter    implements TournamentExporter
    ├── security/
    │   └── Sha256PasswordHasher     implements PasswordHasher
    ├── messaging/
    │   ├── InMemoryEventBus         implements EventBus
    │   ├── BracketAdvancer          subscriber: schedule next match + auto-finish
    │   └── AuditEventLogger         subscriber: writes events to audit table
    └── config/
        └── AppContext               composition root (manual DI)
```

## Architecture rule

```
presentation ──▶ domain
                   ▲
                   │
            infrastructure
```

- `domain` imports nothing outside `domain` and the JDK
- `infrastructure` imports `domain` (implements its ports)
- `presentation` imports `domain` only
- `App.java` + `AppContext` are the only places that know about both —
  they instantiate concrete adapters and inject them into use cases

This is the architecture-level enforcement of the VAVA rule "presentation must
not access the database."

## Feature highlights

- **4 roles**: Organizer (full power), Referee (score assigned tournaments
  only), Player (self-register, object results), Guest (browse public
  tournaments).
- **Tournament lifecycle**: `DRAFT → REGISTRATION → IN_PROGRESS → FINISHED`,
  triggered via the colored status pill (organizer-only). The transition to
  `FINISHED` is automatic when the last match completes.
- **Two formats**: single-elimination (with BYEs) and round-robin (all rounds
  generated up front).
- **Three sports**: chess (1 / 0.5 / 0), football (3 / 1 / 0), tennis
  (1 / 0 / 0). Pluggable via `SportRules`.
- **Match objections**: a player can object their most recent completed match
  once; the organizer accepts or rejects. Bracket cell shows a red `!` marker.
- **Per-tournament referee assignment**: organizer picks which referees may
  score which tournament.
- **Self-registration**: players see a "Register me" button on tournaments in
  `REGISTRATION` state.
- **First-login codes**: every player account is born with a random 10-char
  code (no confusable chars). The organizer reads/copies it from
  Settings → Players. On first sign-in a forced password-change dialog wipes
  the plaintext from the DB.
- **Live refresh**: a 2-second polling timer hashes sidebar + detail state and
  re-renders only when something changed — multiple instances on the same
  Postgres see each other's edits within ~2 s.
- **Concurrency-safe writes**: `matches` has a `UNIQUE (tournament_id,
  round_number, match_order)` and inserts use `ON CONFLICT DO NOTHING` so two
  bracket-advancement subscribers racing on sibling completion can't
  double-insert; tournament auto-finish uses an atomic compare-and-set on
  `status`; score writes are conditional on the row still being SCHEDULED /
  IN_PROGRESS.
- **Light / Dark theme** (FlatLaf), runtime locale switch (SK / EN).

## VAVA requirements coverage

| # | VAVA req | Where |
|---|---|---|
| 1 | Multi-layered (presentation/business/data) | `presentation/` → `domain/` ← `infrastructure/`; deps verified by inspection |
| 2 | Collections | `NavigableMap`, `EnumMap`, `TreeMap`, `Map`, `ArrayList`, `LinkedHashMap` across services |
| 3 | Logging (business + errors) | SLF4J + Logback, console + rolling daily file |
| 4 | Localisation SK + EN | runtime switch on login screen + Settings → General |
| 5 | XML import + export | `infrastructure/xml/Dom*` (DOM, XXE-hardened) |
| 6 | Regex | `domain/validation/Validators` — FIDE, IBAN, phone, country, score, plus case-insensitive filter |
| 7 | JDBC, no ORM | every adapter uses `PreparedStatement` |
| 8 | Validation + SQL injection guard | parameterised queries; validators run before persistence |
| 9 | GUI | Swing — multiple frames + dialogs |
| 10 | 3+ roles | `ORGANIZER` / `REFEREE` / `PLAYER` / `GUEST` with role-gated buttons and panels |
| 11 | 5–8 screens | login + main + detail + edit + score + objection + resolve + settings + change-password |
| 12 | Lombok | `@Data @Builder @NoArgsConstructor @AllArgsConstructor` on all models |

## Design patterns

| Pattern | Where |
|---|---|
| **Onion / Hexagonal** | top-level packages + dependency rule |
| **Strategy (1)** | `BracketStrategy` for tournament format |
| **Strategy (2)** | `SportRules` for points-per-result (chess/football/tennis) |
| **Repository** | `domain/port/*Repository` interfaces with JDBC adapters |
| **Composition root / DI** | `AppContext` wires everything; no DI framework |
| **Observer / pub-sub** | `EventBus` + `MatchScoreEvent` + `ObjectionEvent` + subscribers (`BracketAdvancer`, `AuditEventLogger`) |
| **Builder** | Lombok `@Builder` on all POJOs |
| **Registry / factory** | `BracketEngine.of(Format)`, `SportRulesRegistry.forSport(Sport)` |
| **State** | Tournament status pill drives which actions are available |

## Testing

```bash
mvn test           # unit tests (bracket sizing, BYEs, round-robin pairing count, score regex, filter regex)
mvn clean package  # produces fat JAR
```

## Project documentation

- `VISION.md` — submission Vision document (course-template structure)
- `DOCUMENTATION.md` — full technical documentation, Onion layers, concurrency strategy, security model, self-evaluation against the 12 mandatory VAVA items
- `docs/` — PlantUML sources for component + ArchiMate diagrams
