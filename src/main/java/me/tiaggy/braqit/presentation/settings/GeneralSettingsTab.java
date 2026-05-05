package me.tiaggy.braqit.presentation.settings;

import com.formdev.flatlaf.FlatDarkLaf;
import com.formdev.flatlaf.FlatLightLaf;
import me.tiaggy.braqit.domain.i18n.I18n;
import me.tiaggy.braqit.domain.model.Tournament;
import me.tiaggy.braqit.domain.model.User;
import me.tiaggy.braqit.domain.model.enums.Role;
import me.tiaggy.braqit.domain.port.RosterImporter;
import me.tiaggy.braqit.domain.port.TournamentExporter;
import me.tiaggy.braqit.domain.usecase.ChangePasswordUseCase;
import me.tiaggy.braqit.domain.usecase.TournamentUseCase;
import me.tiaggy.braqit.presentation.auth.ChangePasswordDialog;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;

import javax.swing.*;
import javax.swing.border.EmptyBorder;
import javax.swing.filechooser.FileNameExtensionFilter;
import java.awt.*;
import java.io.File;
import java.util.Locale;

public class GeneralSettingsTab extends JPanel {

    private static final Logger log = LoggerFactory.getLogger(GeneralSettingsTab.class);

    private final RosterImporter rosterImporter;
    private final TournamentExporter exporter;
    private final TournamentUseCase tournaments;

    public GeneralSettingsTab(Runnable onLocaleChange, Runnable onThemeChange,
                              ChangePasswordUseCase changePassword, User user,
                              RosterImporter rosterImporter, TournamentExporter exporter,
                              TournamentUseCase tournaments) {
        super(new GridBagLayout());
        this.rosterImporter = rosterImporter;
        this.exporter = exporter;
        this.tournaments = tournaments;

        setBorder(new EmptyBorder(24, 24, 24, 24));
        GridBagConstraints g = new GridBagConstraints();
        g.insets = new Insets(8, 8, 8, 8);
        g.fill = GridBagConstraints.HORIZONTAL;
        g.anchor = GridBagConstraints.NORTHWEST;

        JLabel localeLabel = new JLabel(I18n.t("login.locale"));
        JComboBox<LocaleItem> localeCombo = new JComboBox<>(new LocaleItem[]{
                new LocaleItem(new Locale("sk"), I18n.t("login.locale.sk")),
                new LocaleItem(new Locale("en"), I18n.t("login.locale.en")),
        });
        localeCombo.setSelectedIndex(I18n.getLocale().getLanguage().equals("en") ? 1 : 0);
        localeCombo.addActionListener(e -> {
            LocaleItem sel = (LocaleItem) localeCombo.getSelectedItem();
            if (sel != null) {
                I18n.setLocale(sel.locale);
                onLocaleChange.run();
            }
        });

        JLabel themeLabel = new JLabel(I18n.t("settings.theme"));
        JComboBox<String> themeCombo = new JComboBox<>(new String[]{
                I18n.t("settings.theme.light"),
                I18n.t("settings.theme.dark")
        });
        themeCombo.setSelectedIndex(UIManager.getLookAndFeel().getName().toLowerCase().contains("dark") ? 1 : 0);
        themeCombo.addActionListener(e -> {
            try {
                if (themeCombo.getSelectedIndex() == 1) FlatDarkLaf.setup();
                else FlatLightLaf.setup();
                FlatLightLaf.updateUI();
                onThemeChange.run();
            } catch (Exception ex) {
                JOptionPane.showMessageDialog(this, ex.getMessage(),
                        I18n.t("common.error"), JOptionPane.ERROR_MESSAGE);
            }
        });

        JLabel securityLabel = new JLabel(I18n.t("settings.tab.security"));
        JButton changePasswordBtn = new JButton(I18n.t("password.change.title"));
        changePasswordBtn.addActionListener(e -> {
            Window owner = SwingUtilities.getWindowAncestor(this);
            ChangePasswordDialog dlg = new ChangePasswordDialog(owner, changePassword, user.getId(),
                    ChangePasswordDialog.Mode.SELF);
            dlg.setLocationRelativeTo(this);
            dlg.setVisible(true);
            if (dlg.wasChanged()) {
                JOptionPane.showMessageDialog(this, I18n.t("password.changed"),
                        I18n.t("common.info"), JOptionPane.INFORMATION_MESSAGE);
            }
        });
        boolean canChange = user.getRole() != Role.GUEST;
        securityLabel.setVisible(canChange);
        changePasswordBtn.setVisible(canChange);

        JLabel ioLabel = new JLabel(I18n.t("settings.tab.io"));
        JButton importBtn = new JButton(I18n.t("reports.import.roster"));
        importBtn.addActionListener(e -> importRoster());
        JButton exportBtn = new JButton(I18n.t("reports.export.tournament"));
        exportBtn.addActionListener(e -> exportTournament());
        JPanel ioButtons = new JPanel(new GridLayout(1, 2, 8, 0));
        ioButtons.add(importBtn);
        ioButtons.add(exportBtn);
        JLabel ioHint = new JLabel("<html><i>" + I18n.t("reports.hint") + "</i></html>");
        ioHint.setForeground(UIManager.getColor("Label.disabledForeground"));
        boolean canIO = user.getRole() == Role.ORGANIZER && rosterImporter != null && exporter != null;
        ioLabel.setVisible(canIO);
        ioButtons.setVisible(canIO);
        ioHint.setVisible(canIO);

        JLabel about = new JLabel("<html><b>BraqIT</b> · 1.0.0<br> · STU FIIT 2025/2026<br>");
        about.setForeground(UIManager.getColor("Label.disabledForeground"));

        int y = 0;
        g.gridy = y; g.gridx = 0; g.weightx = 0; add(localeLabel, g);
        g.gridx = 1; g.weightx = 1; add(localeCombo, g);

        y++; g.gridy = y; g.gridx = 0; g.weightx = 0; add(themeLabel, g);
        g.gridx = 1; g.weightx = 1; add(themeCombo, g);

        if (canChange) {
            y++; g.gridy = y; g.gridx = 0; g.weightx = 0;
            g.insets = new Insets(20, 8, 8, 8);
            add(securityLabel, g);
            g.gridx = 1; g.weightx = 1;
            add(changePasswordBtn, g);
            g.insets = new Insets(8, 8, 8, 8);
        }

        if (canIO) {
            y++; g.gridy = y; g.gridx = 0; g.weightx = 0;
            g.insets = new Insets(20, 8, 8, 8);
            add(ioLabel, g);
            g.gridx = 1; g.weightx = 1;
            add(ioButtons, g);
            g.insets = new Insets(0, 8, 8, 8);
            y++; g.gridy = y; g.gridx = 1; g.weightx = 1;
            add(ioHint, g);
            g.insets = new Insets(8, 8, 8, 8);
        }

        y++; g.gridy = y; g.gridx = 0; g.weightx = 1; g.gridwidth = 2;
        g.insets = new Insets(32, 8, 8, 8);
        add(about, g);
        y++; g.gridy = y; g.weighty = 1; add(Box.createVerticalGlue(), g);
    }

    private void importRoster() {
        JFileChooser ch = new JFileChooser();
        ch.setFileFilter(new FileNameExtensionFilter("XML files", "xml"));
        if (ch.showOpenDialog(this) != JFileChooser.APPROVE_OPTION) return;
        try {
            int n = rosterImporter.importFromFile(ch.getSelectedFile());
            JOptionPane.showMessageDialog(this, String.format(I18n.t("reports.import.success"), n),
                    I18n.t("common.info"), JOptionPane.INFORMATION_MESSAGE);
        } catch (Exception ex) {
            log.error("Import failed", ex);
            JOptionPane.showMessageDialog(this, String.format(I18n.t("reports.import.failed"), ex.getMessage()),
                    I18n.t("common.error"), JOptionPane.ERROR_MESSAGE);
        }
    }

    private void exportTournament() {
        java.util.List<Tournament> all = tournaments.findAll();
        if (all.isEmpty()) {
            JOptionPane.showMessageDialog(this, I18n.t("empty.no.tournaments"),
                    I18n.t("common.warning"), JOptionPane.INFORMATION_MESSAGE);
            return;
        }
        TournamentEntry[] arr = all.stream().map(TournamentEntry::new).toArray(TournamentEntry[]::new);
        TournamentEntry chosen = (TournamentEntry) JOptionPane.showInputDialog(this, I18n.t("menu.tournaments"),
                I18n.t("reports.export.tournament"), JOptionPane.QUESTION_MESSAGE, null,
                arr, arr[0]);
        if (chosen == null) return;
        Tournament t = chosen.tournament;
        JFileChooser ch = new JFileChooser();
        ch.setSelectedFile(new File(safeFileName(t.getName()) + ".xml"));
        ch.setFileFilter(new FileNameExtensionFilter("XML files", "xml"));
        if (ch.showSaveDialog(this) != JFileChooser.APPROVE_OPTION) return;
        try {
            exporter.exportTournament(t.getId(), ch.getSelectedFile());
            JOptionPane.showMessageDialog(this,
                    String.format(I18n.t("reports.export.success"), ch.getSelectedFile().getAbsolutePath()),
                    I18n.t("common.info"), JOptionPane.INFORMATION_MESSAGE);
        } catch (Exception ex) {
            log.error("Export failed", ex);
            JOptionPane.showMessageDialog(this, String.format(I18n.t("reports.export.failed"), ex.getMessage()),
                    I18n.t("common.error"), JOptionPane.ERROR_MESSAGE);
        }
    }

    private static String safeFileName(String s) {
        if (s == null || s.isBlank()) return "tournament";
        return s.trim().replaceAll("[\\\\/:*?\"<>|]", "_").replaceAll("\\s+", "_");
    }

    private record LocaleItem(Locale locale, String label) {
        @Override public String toString() { return label; }
    }

    private record TournamentEntry(Tournament tournament) {
        @Override public String toString() { return tournament.getName(); }
    }
}
