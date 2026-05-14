package me.tiaggy.braqit.presentation.tournament;

import me.tiaggy.braqit.domain.i18n.I18n;
import me.tiaggy.braqit.domain.model.Match;
import me.tiaggy.braqit.domain.model.MatchObjection;
import me.tiaggy.braqit.domain.model.Player;
import me.tiaggy.braqit.domain.model.PlayerStanding;
import me.tiaggy.braqit.domain.model.Tournament;
import me.tiaggy.braqit.domain.model.User;
import me.tiaggy.braqit.domain.model.enums.MatchStatus;
import me.tiaggy.braqit.domain.model.enums.ObjectionStatus;
import me.tiaggy.braqit.domain.model.enums.Role;
import me.tiaggy.braqit.domain.model.enums.TournamentStatus;
import me.tiaggy.braqit.domain.usecase.ObjectionUseCase;
import me.tiaggy.braqit.domain.usecase.PlayerUseCase;
import me.tiaggy.braqit.domain.usecase.ScoringUseCase;
import me.tiaggy.braqit.domain.usecase.TournamentUseCase;
import me.tiaggy.braqit.presentation.components.BracketView;
import me.tiaggy.braqit.presentation.components.StatusBadge;
import me.tiaggy.braqit.presentation.objection.ObjectionDialog;
import me.tiaggy.braqit.presentation.objection.ResolveObjectionDialog;
import me.tiaggy.braqit.presentation.score.ScoreEntryDialog;

import javax.swing.*;
import javax.swing.border.EmptyBorder;
import javax.swing.event.AncestorEvent;
import javax.swing.event.AncestorListener;
import javax.swing.table.DefaultTableModel;
import java.awt.*;
import java.util.HashMap;
import java.util.HashSet;
import java.util.List;
import java.util.Map;
import java.util.NavigableMap;
import java.util.Optional;
import java.util.Set;
import java.util.function.Consumer;

public class TournamentDetailPanel extends JPanel {

    private final User user;
    private final TournamentUseCase tournaments;
    private final PlayerUseCase players;
    private final ScoringUseCase scoring;
    private final ObjectionUseCase objections;
    private final Consumer<Long> onEdit;

    private JLabel titleLabel;
    private JLabel subtitleLabel;
    private StatusBadge statusBadge;
    private JButton editButton;
    private JButton registerMeButton;
    private JTabbedPane tabs;
    private final BracketView bracketView = new BracketView();
    private final DefaultTableModel standingsModel;
    private final JTable standingsTable;
    private final DefaultTableModel registeredModel;
    private final JTable registeredTable;

    private Tournament current;

    private static final int OBJECTION_POLL_MS = 5000;
    private Timer objectionPollTimer;
    private Set<Long> lastObjectedIds = Set.of();

    public TournamentDetailPanel(User user,
                                 TournamentUseCase tournaments,
                                 PlayerUseCase players,
                                 ScoringUseCase scoring,
                                 ObjectionUseCase objections,
                                 Consumer<Long> onEdit) {
        super(new BorderLayout());
        this.user = user;
        this.tournaments = tournaments;
        this.players = players;
        this.scoring = scoring;
        this.objections = objections;
        this.onEdit = onEdit;
        setBorder(new EmptyBorder(24, 32, 24, 32));

        add(buildHeader(), BorderLayout.NORTH);

        registeredModel = new DefaultTableModel(new Object[]{
                I18n.t("tournament.col.seed"),
                I18n.t("standings.col.player"),
                I18n.t("player.field.country")
        }, 0) { @Override public boolean isCellEditable(int r, int c) { return false; } };
        registeredTable = new JTable(registeredModel);
        registeredTable.getTableHeader().setReorderingAllowed(false);

        standingsModel = new DefaultTableModel(new Object[]{
                I18n.t("standings.col.rank"),
                I18n.t("standings.col.player"),
                I18n.t("standings.col.played"),
                I18n.t("standings.col.won"),
                I18n.t("standings.col.drawn"),
                I18n.t("standings.col.lost"),
                I18n.t("standings.col.points")
        }, 0) { @Override public boolean isCellEditable(int r, int c) { return false; } };
        standingsTable = new JTable(standingsModel);
        standingsTable.getTableHeader().setReorderingAllowed(false);

        bracketView.setOnMatchClick(this::onMatchClicked);

        tabs = new JTabbedPane();
        add(tabs, BorderLayout.CENTER);

        addAncestorListener(new AncestorListener() {
            @Override public void ancestorAdded(AncestorEvent e)   { startObjectionPolling(); }
            @Override public void ancestorRemoved(AncestorEvent e) { stopObjectionPolling(); }
            @Override public void ancestorMoved(AncestorEvent e)   { }
        });
    }

    private void startObjectionPolling() {
        if (objectionPollTimer != null && objectionPollTimer.isRunning()) return;
        objectionPollTimer = new Timer(OBJECTION_POLL_MS, e -> pollObjectionChanges());
        objectionPollTimer.start();
    }

    private void stopObjectionPolling() {
        if (objectionPollTimer != null) {
            objectionPollTimer.stop();
            objectionPollTimer = null;
        }
    }

    private void pollObjectionChanges() {
        if (current == null) return;
        try {
            Set<Long> pendingNow = new HashSet<>();
            for (MatchObjection o : objections.findByTournament(current.getId())) {
                if (o.getStatus() == ObjectionStatus.PENDING) pendingNow.add(o.getMatchId());
            }
            if (!pendingNow.equals(lastObjectedIds)) {
                rebuildTabs();
            }
        } catch (RuntimeException ignored) {
            // Transient DB hiccup — try again on the next tick.
        }
    }

    private JPanel buildHeader() {
        JPanel header = new JPanel(new BorderLayout(16, 0));
        header.setOpaque(false);
        header.setBorder(new EmptyBorder(0, 0, 16, 0));

        JPanel left = new JPanel();
        left.setOpaque(false);
        left.setLayout(new BoxLayout(left, BoxLayout.Y_AXIS));
        titleLabel = new JLabel("…");
        titleLabel.setFont(titleLabel.getFont().deriveFont(Font.BOLD, 24f));
        subtitleLabel = new JLabel("");
        subtitleLabel.setForeground(UIManager.getColor("Label.disabledForeground"));
        subtitleLabel.setBorder(new EmptyBorder(4, 0, 0, 0));
        left.add(titleLabel);
        left.add(subtitleLabel);

        JPanel right = new JPanel(new FlowLayout(FlowLayout.RIGHT, 8, 0));
        right.setOpaque(false);
        statusBadge = new StatusBadge(TournamentStatus.DRAFT);
        if (user.getRole() == Role.ORGANIZER) {
            statusBadge.setInteractive(true, this::onStatusChange);
        }
        right.add(statusBadge);

        registerMeButton = new JButton(I18n.t("tournament.self.register"));
        registerMeButton.putClientProperty("JButton.buttonType", "default");
        registerMeButton.addActionListener(e -> onSelfRegister());
        registerMeButton.setVisible(false);
        right.add(registerMeButton);

        editButton = new JButton(I18n.t("common.edit"));
        editButton.putClientProperty("JButton.buttonType", "roundRect");
        editButton.addActionListener(e -> { if (current != null) onEdit.accept(current.getId()); });
        right.add(editButton);

        header.add(left, BorderLayout.WEST);
        header.add(right, BorderLayout.EAST);
        return header;
    }

    private boolean playerCanSelfRegister() {
        if (current == null) return false;
        if (user.getRole() != Role.PLAYER) return false;
        if (user.getPlayerId() == null) return false;
        if (current.getStatus() != TournamentStatus.REGISTRATION) return false;
        long pid = user.getPlayerId();
        return tournaments.registeredPlayers(current.getId()).stream()
                .noneMatch(p -> p.getId() != null && p.getId() == pid);
    }

    private void onSelfRegister() {
        if (current == null || user.getPlayerId() == null) return;
        try {
            tournaments.selfRegister(current.getId(), user.getPlayerId());
            JOptionPane.showMessageDialog(this, I18n.t("tournament.self.register.done"),
                    I18n.t("common.info"), JOptionPane.INFORMATION_MESSAGE);
            load(current.getId());
        } catch (Exception ex) {
            JOptionPane.showMessageDialog(this, ex.getMessage(),
                    I18n.t("common.error"), JOptionPane.ERROR_MESSAGE);
        }
    }

    public void load(long tournamentId) {
        int previousTabIdx = tabs == null ? -1 : tabs.getSelectedIndex();
        current = tournaments.findById(tournamentId);
        titleLabel.setText(current.getName());
        subtitleLabel.setText(I18n.t("sport." + current.getSport().name())
                + "  ·  " + I18n.t("format." + current.getFormat().name())
                + (current.getLocation() == null || current.getLocation().isBlank()
                    ? "" : "  ·  " + current.getLocation()));
        statusBadge.update(current.getStatus());
        editButton.setVisible(user.getRole() == Role.ORGANIZER);
        registerMeButton.setVisible(playerCanSelfRegister());

        rebuildTabs();
        if (previousTabIdx >= 0 && previousTabIdx < tabs.getTabCount()) {
            tabs.setSelectedIndex(previousTabIdx);
        }
    }

    private void rebuildTabs() {
        tabs.removeAll();

        NavigableMap<Integer, List<Match>> byRound = tournaments.matchesByRound(current.getId());
        boolean hasMatches = !byRound.isEmpty();
        boolean anyCompleted = byRound.values().stream().flatMap(List::stream)
                .anyMatch(m -> m.getStatus() == MatchStatus.COMPLETED);

        if (hasMatches) {
            Map<Long, String> playerNames = new HashMap<>();
            for (Player p : players.findAll()) playerNames.put(p.getId(), p.getFullName());
            Set<Long> objectedIds = new HashSet<>();
            for (MatchObjection o : objections.findByTournament(current.getId())) {
                if (o.getStatus() == ObjectionStatus.PENDING) objectedIds.add(o.getMatchId());
            }
            lastObjectedIds = objectedIds;
            bracketView.update(byRound, current.getFormat(), playerNames, objectedIds);
            tabs.addTab(I18n.t("bracket.title"), wrap(new JScrollPane(bracketView)));
        } else {
            lastObjectedIds = Set.of();
            populateRegistered();
            tabs.addTab(I18n.t("tournament.players.registered"), wrap(new JScrollPane(registeredTable)));
        }

        if (anyCompleted) {
            populateStandings();
            tabs.addTab(I18n.t("standings.title"), wrap(new JScrollPane(standingsTable)));
        }
    }

    private JPanel wrap(JComponent c) {
        JPanel w = new JPanel(new BorderLayout());
        w.setOpaque(false);
        w.setBorder(new EmptyBorder(8, 0, 0, 0));
        w.add(c, BorderLayout.CENTER);
        return w;
    }

    private void populateRegistered() {
        registeredModel.setRowCount(0);
        List<Player> regs = tournaments.registeredPlayers(current.getId());
        int seed = 1;
        for (Player p : regs) {
            registeredModel.addRow(new Object[]{
                    seed++,
                    p.getFullName(),
                    p.getCountry() == null ? "" : p.getCountry()
            });
        }
    }

    private void populateStandings() {
        standingsModel.setRowCount(0);
        int rank = 1;
        for (PlayerStanding s : tournaments.standings(current.getId())) {
            standingsModel.addRow(new Object[]{
                    rank++, s.getPlayerName(), s.getPlayed(),
                    s.getWon(), s.getDrawn(), s.getLost(), s.getPoints()
            });
        }
    }

    private void onStatusChange(TournamentStatus newStatus) {
        if (current == null || newStatus == current.getStatus()) return;
        try {
            tournaments.updateStatus(current.getId(), newStatus);
            current.setStatus(newStatus);
            statusBadge.update(newStatus);
        } catch (Exception ex) {
            JOptionPane.showMessageDialog(this, ex.getMessage(),
                    I18n.t("common.error"), JOptionPane.ERROR_MESSAGE);
        }
    }

    private void onMatchClicked(Match m) {
        if (m.getStatus() == MatchStatus.BYE) return;

        Map<Long, String> names = new HashMap<>();
        for (Player p : players.findAll()) names.put(p.getId(), p.getFullName());
        Window owner = SwingUtilities.getWindowAncestor(this);
        Optional<MatchObjection> existing = objections.findByMatch(m.getId());

        switch (user.getRole()) {
            case ORGANIZER -> {
                if (existing.isPresent() && existing.get().getStatus() == ObjectionStatus.PENDING) {
                    ResolveObjectionDialog dlg = new ResolveObjectionDialog(owner, objections, existing.get(), m,
                            names, user.getId());
                    dlg.setLocationRelativeTo(this);
                    dlg.setVisible(true);
                    if (dlg.wasResolved()) rebuildTabs();
                } else {
                    ScoreEntryDialog dlg = new ScoreEntryDialog(owner, scoring, m, names, user,
                            current == null ? null : current.getSport());
                    dlg.setLocationRelativeTo(this);
                    dlg.setVisible(true);
                    if (dlg.wasSubmitted()) rebuildTabs();
                }
            }
            case REFEREE -> {
                if (user.getId() == null
                        || !tournaments.isAssignedReferee(m.getTournamentId(), user.getId())) {
                    showInfo(I18n.t("score.referee.not.assigned"));
                    return;
                }
                ScoreEntryDialog dlg = new ScoreEntryDialog(owner, scoring, m, names, user,
                            current == null ? null : current.getSport());
                dlg.setLocationRelativeTo(this);
                dlg.setVisible(true);
                if (dlg.wasSubmitted()) rebuildTabs();
            }
            case PLAYER -> {
                if (m.getStatus() != MatchStatus.COMPLETED) return;
                Long pid = user.getPlayerId();
                if (pid == null) {
                    showInfo(I18n.t("objection.player.not.linked"));
                    return;
                }
                if (existing.isPresent()) {
                    showInfo(I18n.t("objection.already.exists") + ": " + existing.get().getStatus());
                    return;
                }
                if (!objections.canObject(m.getId(), pid)) {
                    showInfo(I18n.t("objection.not.eligible"));
                    return;
                }
                String p1 = names.getOrDefault(m.getPlayer1Id(), "?");
                String p2 = names.getOrDefault(m.getPlayer2Id(), "?");
                ObjectionDialog dlg = new ObjectionDialog(owner, objections, m, pid, p1, p2);
                dlg.setLocationRelativeTo(this);
                dlg.setVisible(true);
                if (dlg.wasSubmitted()) rebuildTabs();
            }
            case GUEST -> {
                showInfo(I18n.t("score.no.permission"));
            }
        }
    }

    private void showInfo(String msg) {
        JOptionPane.showMessageDialog(this, msg, I18n.t("common.info"), JOptionPane.INFORMATION_MESSAGE);
    }

    public Tournament getCurrent() { return current; }
    public void clearCurrent() { current = null; }
}
