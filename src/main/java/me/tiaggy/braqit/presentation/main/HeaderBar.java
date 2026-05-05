package me.tiaggy.braqit.presentation.main;

import me.tiaggy.braqit.domain.i18n.I18n;
import me.tiaggy.braqit.domain.model.User;
import me.tiaggy.braqit.domain.model.enums.Role;

import javax.swing.*;
import javax.swing.border.EmptyBorder;
import java.awt.*;
import java.util.Locale;

/** Top bar: hamburger · brand · user pill · [switch user (organizer)] · locale · sign out · settings. */
public class HeaderBar extends JPanel {

    private final UserPill userPill;

    public HeaderBar(User user,
                     Runnable onToggleSidebar,
                     Runnable onToggleLocale,
                     Runnable onSettings,
                     Runnable onLogout,
                     Runnable onSwitchUser) {
        super(new BorderLayout());
        setBorder(new EmptyBorder(10, 16, 10, 16));
        applyBottomBorder();

        // Left: hamburger + brand
        JPanel left = new JPanel(new FlowLayout(FlowLayout.LEFT, 12, 0));
        left.setOpaque(false);
        JButton hamburger = new JButton("≡");
        hamburger.setFont(hamburger.getFont().deriveFont(Font.PLAIN, 18f));
        hamburger.putClientProperty("JButton.buttonType", "borderless");
        hamburger.setToolTipText(I18n.t("header.toggle.sidebar"));
        hamburger.addActionListener(e -> onToggleSidebar.run());
        left.add(hamburger);

        JLabel brand = new JLabel("BraqIT");
        brand.setFont(brand.getFont().deriveFont(Font.BOLD, 18f));
        left.add(brand);

        add(left, BorderLayout.WEST);

        // Right: user pill + (switch user) + locale + sign out + settings
        JPanel right = new JPanel(new FlowLayout(FlowLayout.RIGHT, 8, 0));
        right.setOpaque(false);

        userPill = new UserPill(user.getUsername()
                + " · " + I18n.t("role." + user.getRole().name()));
        right.add(userPill);

        if (user.getRole() == Role.ORGANIZER) {
            JButton switchBtn = new JButton(I18n.t("header.switch.user"));
            switchBtn.putClientProperty("JButton.buttonType", "roundRect");
            switchBtn.setToolTipText(I18n.t("header.switch.user.tooltip"));
            switchBtn.addActionListener(e -> onSwitchUser.run());
            right.add(switchBtn);
        }

        Locale loc = I18n.getLocale();
        JButton localeBtn = new JButton(loc.getLanguage().equalsIgnoreCase("en") ? "EN" : "SK");
        localeBtn.putClientProperty("JButton.buttonType", "roundRect");
        localeBtn.setToolTipText(I18n.t("login.locale"));
        localeBtn.addActionListener(e -> onToggleLocale.run());
        right.add(localeBtn);

        JButton logout = new JButton(I18n.t("menu.logout"));
        logout.putClientProperty("JButton.buttonType", "roundRect");
        logout.addActionListener(e -> onLogout.run());
        right.add(logout);

        JButton settings = new JButton("⚙");
        settings.setFont(settings.getFont().deriveFont(Font.PLAIN, 16f));
        settings.putClientProperty("JButton.buttonType", "roundRect");
        settings.setToolTipText(I18n.t("settings.title"));
        settings.addActionListener(e -> onSettings.run());
        right.add(settings);

        add(right, BorderLayout.EAST);
    }

    @Override
    public void updateUI() {
        super.updateUI();
        applyBottomBorder();
    }

    private void applyBottomBorder() {
        Color sep = UIManager.getColor("Separator.foreground");
        if (sep == null) sep = UIManager.getColor("Component.borderColor");
        if (sep == null) sep = new Color(0xE5, 0xE7, 0xEB);
        setBorder(BorderFactory.createCompoundBorder(
                BorderFactory.createMatteBorder(0, 0, 1, 0, sep),
                new EmptyBorder(10, 16, 10, 16)));
    }

    /** Small rounded pill that re-resolves its theme colors on look-and-feel change. */
    private static class UserPill extends JLabel {
        UserPill(String text) {
            super(text);
            setOpaque(true);
            setBorder(new EmptyBorder(4, 12, 4, 12));
            setFont(getFont().deriveFont(Font.PLAIN, 12f));
            applyThemeColors();
        }

        @Override
        public void updateUI() {
            super.updateUI();
            applyThemeColors();
        }

        private void applyThemeColors() {
            Color bg = UIManager.getColor("Button.background");
            Color fg = UIManager.getColor("Label.foreground");
            if (bg == null) bg = new Color(0xE5, 0xE7, 0xEB);
            if (fg == null) fg = Color.DARK_GRAY;
            setBackground(bg);
            setForeground(fg);
        }
    }
}
