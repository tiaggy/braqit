package me.tiaggy.braqit;

import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import me.tiaggy.braqit.domain.i18n.I18n;
import me.tiaggy.braqit.infrastructure.config.AppContext;
import me.tiaggy.braqit.infrastructure.persistence.jdbc.Database;
import me.tiaggy.braqit.presentation.login.LoginFrame;

import javax.swing.*;

public final class App {
    private static final Logger log = LoggerFactory.getLogger(App.class);

    private App() {}

    public static void main(String[] args) {
        try {
            UIManager.setLookAndFeel(UIManager.getSystemLookAndFeelClassName());
        } catch (Exception e) {
            log.warn("Could not set system look and feel: {}", e.getMessage());
        }
        I18n.init();
        Database.init();
        AppContext ctx = new AppContext();
        SwingUtilities.invokeLater(() -> new LoginFrame(ctx).setVisible(true));
    }
}
