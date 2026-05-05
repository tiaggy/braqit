package me.tiaggy.braqit.presentation.settings;

import me.tiaggy.braqit.domain.i18n.I18n;
import me.tiaggy.braqit.domain.model.User;
import me.tiaggy.braqit.domain.model.enums.Role;
import me.tiaggy.braqit.infrastructure.config.AppContext;

import javax.swing.*;
import java.awt.*;

public class SettingsDialog extends JDialog {

    public SettingsDialog(Window owner, AppContext ctx, User user, Runnable onLocaleChange, Runnable onThemeChange) {
        super(owner, I18n.t("settings.title"), ModalityType.APPLICATION_MODAL);
        JTabbedPane tabs = new JTabbedPane();
        tabs.addTab(I18n.t("settings.tab.general"),
                new GeneralSettingsTab(onLocaleChange, onThemeChange, ctx.getChangePassword(), user,
                        ctx.getRosterImporter(), ctx.getTournamentExporter(), ctx.getTournaments()));
        if (user.getRole() == Role.ORGANIZER) {
            tabs.addTab(I18n.t("settings.tab.players"),  new PlayersTab(ctx.getPlayers()));
            tabs.addTab(I18n.t("settings.tab.referees"), new RefereesTab(ctx.getReferees()));
            tabs.addTab(I18n.t("settings.tab.activity"), new ActivityTab(ctx.getAuditQuery()));
        }
        setContentPane(tabs);
        setMinimumSize(new Dimension(820, 560));
        pack();
    }
}
