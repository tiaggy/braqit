package me.tiaggy.braqit.presentation.login;

import me.tiaggy.braqit.domain.i18n.I18n;
import me.tiaggy.braqit.domain.model.User;
import me.tiaggy.braqit.domain.usecase.AuthenticationUseCase;
import me.tiaggy.braqit.infrastructure.config.AppContext;
import me.tiaggy.braqit.presentation.auth.ChangePasswordDialog;
import me.tiaggy.braqit.presentation.main.MainFrame;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;

import javax.swing.*;
import javax.swing.border.EmptyBorder;
import java.awt.*;
import java.awt.event.ActionEvent;
import java.util.Locale;
import java.util.Optional;

public class LoginFrame extends JFrame {

    private static final Logger log = LoggerFactory.getLogger(LoginFrame.class);
    private static final int CARD_WIDTH = 360;

    private final AppContext ctx;
    private final AuthenticationUseCase auth;

    private JTextField usernameField;
    private JPasswordField passwordField;

    public LoginFrame(AppContext ctx) {
        this.ctx = ctx;
        this.auth = ctx.getAuthentication();
        setTitle("BraqIT");
        setDefaultCloseOperation(EXIT_ON_CLOSE);
        setMinimumSize(new Dimension(520, 540));
        setSize(520, 540);
        setLocationRelativeTo(null);
        build();
    }

    private void build() {
        JPanel root = new JPanel(new BorderLayout());

        JPanel topRight = new JPanel(new FlowLayout(FlowLayout.RIGHT, 0, 0));
        topRight.setOpaque(false);
        topRight.setBorder(new EmptyBorder(12, 12, 0, 16));
        Locale loc = I18n.getLocale();
        JButton localeBtn = new JButton(loc.getLanguage().equalsIgnoreCase("en") ? "EN" : "SK");
        localeBtn.putClientProperty("JButton.buttonType", "roundRect");
        localeBtn.addActionListener(e -> {
            Locale next = I18n.getLocale().getLanguage().equalsIgnoreCase("en")
                    ? new Locale("sk") : new Locale("en");
            I18n.setLocale(next);
            getContentPane().removeAll();
            build();
            revalidate();
            repaint();
        });
        topRight.add(localeBtn);
        root.add(topRight, BorderLayout.NORTH);

        JPanel card = new JPanel();
        card.setLayout(new BoxLayout(card, BoxLayout.Y_AXIS));
        card.setOpaque(false);

        card.add(brandRow("BraqIT", 36f, Font.BOLD, UIManager.getColor("Label.foreground")));
        card.add(brandRow(I18n.t("login.title"), 14f, Font.PLAIN, UIManager.getColor("Label.disabledForeground")));
        card.add(Box.createVerticalStrut(28));

        card.add(formRow(I18n.t("login.username"), null));
        usernameField = new JTextField("admin");
        usernameField.putClientProperty("JTextField.placeholderText", I18n.t("login.username"));
        card.add(fieldRow(usernameField));
        card.add(Box.createVerticalStrut(12));

        card.add(formRow(I18n.t("login.password"), null));
        passwordField = new JPasswordField("password");
        passwordField.putClientProperty("JTextField.placeholderText", I18n.t("login.password"));
        card.add(fieldRow(passwordField));
        card.add(Box.createVerticalStrut(24));

        JButton submit = new JButton(I18n.t("login.submit"));
        submit.putClientProperty("JButton.buttonType", "default");
        submit.addActionListener(this::onLogin);
        getRootPane().setDefaultButton(submit);
        card.add(fieldRow(submit));
        card.add(Box.createVerticalStrut(8));

        JButton guestBtn = new JButton(I18n.t("login.guest"));
        guestBtn.putClientProperty("JButton.buttonType", "borderless");
        guestBtn.addActionListener(e -> onGuest());
        card.add(fieldRow(guestBtn));

        JPanel center = new JPanel(new GridBagLayout());
        center.setOpaque(false);
        center.add(card);
        root.add(center, BorderLayout.CENTER);

        setContentPane(root);
    }

    private JPanel brandRow(String text, float fontSize, int style, Color color) {
        JLabel l = new JLabel(text, SwingConstants.CENTER);
        l.setFont(l.getFont().deriveFont(style, fontSize));
        l.setForeground(color);
        return brandRowComponent(l);
    }

    private JPanel brandRowComponent(JComponent c) {
        JPanel row = new JPanel(new BorderLayout());
        row.setOpaque(false);
        row.add(c, BorderLayout.CENTER);
        row.setMaximumSize(new Dimension(CARD_WIDTH, c.getPreferredSize().height));
        row.setAlignmentX(Component.CENTER_ALIGNMENT);
        return row;
    }

    private JPanel formRow(String text, Color color) {
        JLabel l = new JLabel(text);
        l.setForeground(color != null ? color : UIManager.getColor("Label.foreground"));
        JPanel row = new JPanel(new BorderLayout());
        row.setOpaque(false);
        row.add(l, BorderLayout.WEST);
        row.setMaximumSize(new Dimension(CARD_WIDTH, 18));
        row.setBorder(new EmptyBorder(0, 0, 4, 0));
        row.setAlignmentX(Component.CENTER_ALIGNMENT);
        return row;
    }

    private JPanel fieldRow(JComponent c) {
        c.setPreferredSize(new Dimension(CARD_WIDTH, 40));
        JPanel row = new JPanel(new BorderLayout());
        row.setOpaque(false);
        row.add(c, BorderLayout.CENTER);
        row.setMaximumSize(new Dimension(CARD_WIDTH, 40));
        row.setAlignmentX(Component.CENTER_ALIGNMENT);
        return row;
    }

    private void onLogin(ActionEvent e) {
        String username = usernameField.getText().trim();
        String password = new String(passwordField.getPassword());
        Optional<User> u = auth.login(username, password);
        if (u.isEmpty()) {
            JOptionPane.showMessageDialog(this, I18n.t("login.error"),
                    I18n.t("common.error"), JOptionPane.ERROR_MESSAGE);
            return;
        }
        User user = u.get();
        if (Boolean.TRUE.equals(user.getMustChangePassword())) {
            ChangePasswordDialog dlg = new ChangePasswordDialog(this, ctx.getChangePassword(),
                    user.getId(), ChangePasswordDialog.Mode.FORCED);
            dlg.setLocationRelativeTo(this);
            dlg.setVisible(true);
            if (!dlg.wasChanged()) {
                ctx.getAuthentication().logout();
                return;
            }
            user = ctx.getUserRepository().findById(user.getId()).orElse(user);
            user.setMustChangePassword(false);
        }

        User finalUser = user;
        SwingUtilities.invokeLater(() -> {
            new MainFrame(ctx, finalUser).setVisible(true);
            dispose();
        });
    }

    private void onGuest() {
        User guest = auth.loginAsGuest();
        SwingUtilities.invokeLater(() -> {
            new MainFrame(ctx, guest).setVisible(true);
            dispose();
        });
    }
}
