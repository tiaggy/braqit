package me.tiaggy.braqit.presentation.auth;

import me.tiaggy.braqit.domain.i18n.I18n;
import me.tiaggy.braqit.domain.usecase.ChangePasswordUseCase;

import javax.swing.*;
import javax.swing.border.EmptyBorder;
import java.awt.*;

public class ChangePasswordDialog extends JDialog {

    public enum Mode { FORCED, SELF }

    private boolean changed;

    public ChangePasswordDialog(Window owner, ChangePasswordUseCase useCase, long userId, Mode mode) {
        super(owner, I18n.t(mode == Mode.FORCED ? "password.forced.title" : "password.change.title"),
                ModalityType.APPLICATION_MODAL);

        JPanel root = new JPanel(new BorderLayout(0, 16));
        root.setBorder(new EmptyBorder(20, 24, 20, 24));

        JLabel title = new JLabel(I18n.t(mode == Mode.FORCED ? "password.forced.title" : "password.change.title"));
        title.setFont(title.getFont().deriveFont(Font.BOLD, 18f));

        JLabel subtitle = new JLabel(I18n.t(mode == Mode.FORCED ? "password.forced.subtitle" : "password.change.subtitle"));
        subtitle.setForeground(UIManager.getColor("Label.disabledForeground"));
        subtitle.setBorder(new EmptyBorder(4, 0, 12, 0));

        JPanel header = new JPanel(new BorderLayout());
        header.add(title, BorderLayout.NORTH);
        header.add(subtitle, BorderLayout.CENTER);
        root.add(header, BorderLayout.NORTH);

        JPasswordField currentField = new JPasswordField(20);
        JPasswordField newField     = new JPasswordField(20);
        JPasswordField confirmField = new JPasswordField(20);

        JPanel form = new JPanel(new GridBagLayout());
        GridBagConstraints g = new GridBagConstraints();
        g.insets = new Insets(6, 6, 6, 6); g.fill = GridBagConstraints.HORIZONTAL;
        int y = 0;
        if (mode == Mode.SELF) {
            addPair(form, g, y++, I18n.t("password.current"), currentField);
        }
        addPair(form, g, y++, I18n.t("password.new"),     newField);
        addPair(form, g, y++, I18n.t("password.confirm"), confirmField);
        root.add(form, BorderLayout.CENTER);

        JPanel buttons = new JPanel(new FlowLayout(FlowLayout.RIGHT, 8, 0));
        if (mode == Mode.SELF) {
            JButton cancel = new JButton(I18n.t("common.cancel"));
            cancel.addActionListener(e -> dispose());
            buttons.add(cancel);
        }
        JButton submit = new JButton(I18n.t("common.save"));
        submit.putClientProperty("JButton.buttonType", "default");
        submit.addActionListener(e -> {
            try {
                String np = new String(newField.getPassword());
                String cp = new String(confirmField.getPassword());
                if (!np.equals(cp)) throw new IllegalArgumentException(I18n.t("password.mismatch"));
                if (mode == Mode.SELF) {
                    String old = new String(currentField.getPassword());
                    useCase.changeOwn(userId, old, np);
                } else {
                    useCase.changeForced(userId, np);
                }
                changed = true;
                dispose();
            } catch (Exception ex) {
                JOptionPane.showMessageDialog(this, ex.getMessage(),
                        I18n.t("common.error"), JOptionPane.ERROR_MESSAGE);
            }
        });
        buttons.add(submit);
        root.add(buttons, BorderLayout.SOUTH);

        getRootPane().setDefaultButton(submit);

        if (mode == Mode.FORCED) {
            setDefaultCloseOperation(DO_NOTHING_ON_CLOSE);
        }

        setContentPane(root);
        pack();
        setMinimumSize(new Dimension(440, getHeight()));
    }

    public boolean wasChanged() { return changed; }

    private static void addPair(JPanel p, GridBagConstraints g, int y, String label, JComponent comp) {
        g.gridy = y; g.gridx = 0; g.weightx = 0;
        p.add(new JLabel(label + ":"), g);
        g.gridx = 1; g.weightx = 1;
        p.add(comp, g);
    }
}
