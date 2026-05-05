package me.tiaggy.braqit.presentation.main;

import com.formdev.flatlaf.FlatLaf;
import me.tiaggy.braqit.domain.i18n.I18n;
import me.tiaggy.braqit.domain.model.Match;
import me.tiaggy.braqit.domain.model.Tournament;
import me.tiaggy.braqit.domain.model.User;
import me.tiaggy.braqit.infrastructure.config.AppContext;
import me.tiaggy.braqit.presentation.login.LoginFrame;
import me.tiaggy.braqit.presentation.settings.SettingsDialog;
import me.tiaggy.braqit.presentation.tournament.TournamentDetailPanel;
import me.tiaggy.braqit.presentation.tournament.TournamentEditPanel;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;

import javax.swing.Timer;
import javax.swing.*;
import java.awt.*;
import java.util.List;
import java.util.Locale;
import java.util.NavigableMap;

public class MainFrame extends JFrame {

    private static final Logger log = LoggerFactory.getLogger(MainFrame.class);
    private static final String CARD_EMPTY  = "empty";
    private static final String CARD_DETAIL = "detail";
    private static final String CARD_EDIT   = "edit";
    private static final int REFRESH_INTERVAL_MS = 2000;

    private final AppContext ctx;
    private final User user;

    private final CardLayout bodyCards = new CardLayout();
    private final JPanel body = new JPanel(bodyCards);

    private Sidebar sidebar;
    private JPanel sidebarContainer;
    private boolean sidebarVisible = true;

    private TournamentDetailPanel detailPanel;
    private TournamentEditPanel editPanel;
    private EmptyStatePanel emptyPanel;

    private String currentCard = CARD_EMPTY;
    private long lastSidebarSig = 0L;
    private long lastDetailSig  = 0L;
    private final Timer refreshTimer;

    public MainFrame(AppContext ctx, User user) {
        this.ctx = ctx;
        this.user = user;
        setTitle("BraqIT");
        setDefaultCloseOperation(EXIT_ON_CLOSE);
        setMinimumSize(new Dimension(1200, 760));
        setLocationRelativeTo(null);

        HeaderBar header = new HeaderBar(user,
                this::toggleSidebar, this::toggleLocale, this::openSettings, this::doLogout, this::openSwitchUser);

        sidebar = new Sidebar(user, this::onTournamentSelected, this::openCreateTournament);
        sidebarContainer = new JPanel(new BorderLayout());
        sidebarContainer.add(sidebar, BorderLayout.CENTER);

        emptyPanel  = new EmptyStatePanel(user, this::openCreateTournament);
        detailPanel = new TournamentDetailPanel(user, ctx.getTournaments(), ctx.getPlayers(),
                ctx.getScoring(), ctx.getObjections(), this::openEditTournament);
        editPanel   = new TournamentEditPanel(user, ctx.getTournaments(), ctx.getPlayers(),
                this::onTournamentSaved, this::onEditCancelled, this::onTournamentDeleted);

        body.add(emptyPanel,  CARD_EMPTY);
        body.add(detailPanel, CARD_DETAIL);
        body.add(editPanel,   CARD_EDIT);

        JPanel root = new JPanel(new BorderLayout());
        root.add(header, BorderLayout.NORTH);
        root.add(sidebarContainer, BorderLayout.WEST);
        root.add(body, BorderLayout.CENTER);
        setContentPane(root);

        refreshSidebar();
        showEmpty();

        refreshTimer = new Timer(REFRESH_INTERVAL_MS, e -> tickRefresh());
        refreshTimer.setRepeats(true);
        refreshTimer.start();
    }

    private void refreshSidebar() {
        List<Tournament> visible = ctx.getTournaments().findVisibleFor(user);
        sidebar.setTournaments(visible);
        lastSidebarSig = signatureSidebar(visible);
        emptyPanel.update(!visible.isEmpty());
    }

    private void onTournamentSelected(Long id) {
        if (id == null) { showEmpty(); return; }
        detailPanel.load(id);
        showCard(CARD_DETAIL);
        lastDetailSig = signatureDetail(id);
    }

    private void openCreateTournament() {
        editPanel.load(null);
        showCard(CARD_EDIT);
    }

    private void openEditTournament(Long tournamentId) {
        editPanel.load(tournamentId);
        showCard(CARD_EDIT);
    }

    private void onTournamentSaved(Tournament t) {
        refreshSidebar();
        sidebar.selectTournament(t.getId());
        detailPanel.load(t.getId());
        showCard(CARD_DETAIL);
        lastDetailSig = signatureDetail(t.getId());
    }

    private void onTournamentDeleted() {
        detailPanel.clearCurrent();
        sidebar.selectTournament(null);
        refreshSidebar();
        showEmpty();
    }

    private void onEditCancelled() {
        Tournament cur = detailPanel.getCurrent();
        if (cur != null) {
            sidebar.selectTournament(cur.getId());
            detailPanel.load(cur.getId());
            showCard(CARD_DETAIL);
            lastDetailSig = signatureDetail(cur.getId());
        } else {
            showEmpty();
        }
    }

    private void showEmpty() {
        emptyPanel.update(!ctx.getTournaments().findVisibleFor(user).isEmpty());
        showCard(CARD_EMPTY);
    }

    private void showCard(String name) {
        bodyCards.show(body, name);
        currentCard = name;
    }

    private void toggleSidebar() {
        sidebarVisible = !sidebarVisible;
        sidebarContainer.setVisible(sidebarVisible);
        revalidate();
        repaint();
    }

    private void toggleLocale() {
        Locale next = I18n.getLocale().getLanguage().equalsIgnoreCase("en")
                ? new Locale("sk") : new Locale("en");
        I18n.setLocale(next);
        rebuild();
    }

    private void openSettings() {
        SettingsDialog dlg = new SettingsDialog(this, ctx, user, this::rebuild, () -> {
            SwingUtilities.invokeLater(() -> { FlatLaf.updateUI(); repaint(); });
        });
        dlg.setLocationRelativeTo(this);
        dlg.setVisible(true);
        Tournament cur = detailPanel.getCurrent();
        Long selected = cur == null ? null : cur.getId();
        SwingUtilities.invokeLater(() -> {
            MainFrame next = new MainFrame(ctx, user);
            next.setVisible(true);
            if (selected != null) {
                next.sidebar.selectTournament(selected);
            }
            dispose();
        });
    }

    private void rebuild() {
        SwingUtilities.invokeLater(() -> {
            Long selected = detailPanel.getCurrent() == null ? null : detailPanel.getCurrent().getId();
            MainFrame next = new MainFrame(ctx, user);
            next.setVisible(true);
            if (selected != null) next.sidebar.selectTournament(selected);
            dispose();
        });
    }

    private void doLogout() {
        ctx.getAuthentication().logout();
        SwingUtilities.invokeLater(() -> {
            new LoginFrame(ctx).setVisible(true);
            dispose();
        });
    }

    private void openSwitchUser() {
        if (user.getRole() != me.tiaggy.braqit.domain.model.enums.Role.ORGANIZER) return;
        java.util.List<User> all = ctx.getUserRepository().findAll().stream()
                .filter(u -> u.getId() != null && !u.getId().equals(user.getId()))
                .toList();
        if (all.isEmpty()) return;

        UserEntry[] entries = all.stream().map(UserEntry::new).toArray(UserEntry[]::new);
        UserEntry chosen = (UserEntry) JOptionPane.showInputDialog(this,
                I18n.t("header.switch.user.prompt"),
                I18n.t("header.switch.user"),
                JOptionPane.QUESTION_MESSAGE,
                null, entries, entries[0]);
        if (chosen == null) return;
        User next = ctx.getAuthentication().loginAs(chosen.user.getId());
        SwingUtilities.invokeLater(() -> {
            new MainFrame(ctx, next).setVisible(true);
            dispose();
        });
    }

    private record UserEntry(User user) {
        @Override public String toString() {
            return user.getUsername() + "  ·  " + I18n.t("role." + user.getRole().name());
        }
    }

    private void tickRefresh() {
        try {
            List<Tournament> visible = ctx.getTournaments().findVisibleFor(user);
            long sig = signatureSidebar(visible);
            if (sig != lastSidebarSig) {
                sidebar.setTournaments(visible);
                lastSidebarSig = sig;
            }

            if (CARD_DETAIL.equals(currentCard) && detailPanel.getCurrent() != null) {
                Long id = detailPanel.getCurrent().getId();
                boolean stillVisible = visible.stream()
                        .anyMatch(t -> t.getId() != null && t.getId().equals(id));
                if (!stillVisible) {
                    showEmpty();
                    return;
                }
                long detailSig = signatureDetail(id);
                if (detailSig != lastDetailSig) {
                    detailPanel.load(id);
                    lastDetailSig = detailSig;
                }
            }
        } catch (Exception e) {
            log.warn("Live refresh tick failed: {}", e.getMessage());
        }
    }

    private long signatureSidebar(List<Tournament> ts) {
        long h = 17;
        for (Tournament t : ts) {
            h = h * 31 + (t.getId() == null ? 0 : t.getId());
            h = h * 31 + (t.getName() == null ? 0 : t.getName().hashCode());
            h = h * 31 + t.getStatus().ordinal();
            h = h * 31 + t.getSport().ordinal();
            h = h * 31 + t.getFormat().ordinal();
        }
        return h;
    }

    private long signatureDetail(long tournamentId) {
        long h = 17;
        Tournament t = ctx.getTournaments().findById(tournamentId);
        h = h * 31 + t.getStatus().ordinal();
        h = h * 31 + (t.getName() == null ? 0 : t.getName().hashCode());

        NavigableMap<Integer, List<Match>> byRound = ctx.getTournaments().matchesByRound(tournamentId);
        for (var entry : byRound.entrySet()) {
            for (Match m : entry.getValue()) {
                h = h * 31 + m.getId();
                h = h * 31 + m.getStatus().ordinal();
                h = h * 31 + (m.getWinnerId() == null ? 0L : m.getWinnerId());
                h = h * 31 + (m.getScoreText() == null ? 0 : m.getScoreText().hashCode());
            }
        }
        h = h * 31 + ctx.getTournaments().registeredPlayers(tournamentId).size();
        return h;
    }

    @Override
    public void dispose() {
        if (refreshTimer != null) refreshTimer.stop();
        super.dispose();
    }
}
