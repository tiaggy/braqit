package me.tiaggy.braqit.presentation.main;

import me.tiaggy.braqit.domain.i18n.I18n;
import me.tiaggy.braqit.domain.model.User;
import me.tiaggy.braqit.domain.model.enums.Role;

import javax.swing.*;
import javax.swing.border.EmptyBorder;
import java.awt.*;

public class EmptyStatePanel extends JPanel {

    private final User user;
    private final JLabel message;

    public EmptyStatePanel(User user, Runnable onCreate) {
        super(new GridBagLayout());
        this.user = user;

        JPanel inner = new JPanel();
        inner.setLayout(new BoxLayout(inner, BoxLayout.Y_AXIS));
        inner.setOpaque(false);
        inner.setBorder(new EmptyBorder(48, 48, 48, 48));

        message = new JLabel(I18n.t("empty.select"));
        message.setFont(message.getFont().deriveFont(Font.PLAIN, 18f));
        message.setForeground(UIManager.getColor("Label.disabledForeground"));
        message.setAlignmentX(CENTER_ALIGNMENT);
        message.setBorder(new EmptyBorder(20, 0, 0, 0));

        if (user.getRole() == Role.ORGANIZER) {
            JButton plus = new JButton("+");
            plus.setFont(new Font(Font.SANS_SERIF, Font.PLAIN, 64));
            plus.setPreferredSize(new Dimension(160, 160));
            plus.setMaximumSize(new Dimension(160, 160));
            plus.setAlignmentX(CENTER_ALIGNMENT);
            plus.setFocusPainted(false);
            plus.putClientProperty("JButton.buttonType", "roundRect");
            plus.addActionListener(e -> onCreate.run());
            inner.add(plus);
        }
        inner.add(message);
        add(inner);

        update(false);
    }

    public void update(boolean hasAnyTournaments) {
        if (user.getRole() == Role.ORGANIZER) {
            message.setText(hasAnyTournaments
                    ? I18n.t("empty.organizer.select.or.create")
                    : I18n.t("empty.create"));
        } else {
            message.setText(hasAnyTournaments
                    ? I18n.t("empty.select")
                    : I18n.t("empty.no.tournaments"));
        }
    }
}
