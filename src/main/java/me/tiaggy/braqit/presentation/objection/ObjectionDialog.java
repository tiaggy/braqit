package me.tiaggy.braqit.presentation.objection;

import me.tiaggy.braqit.domain.i18n.I18n;
import me.tiaggy.braqit.domain.model.Match;
import me.tiaggy.braqit.domain.usecase.ObjectionUseCase;

import javax.swing.*;
import javax.swing.border.EmptyBorder;
import java.awt.*;

/** Modal popup for a player to file an objection on their last completed match. */
public class ObjectionDialog extends JDialog {

    private boolean submitted;

    public ObjectionDialog(Window owner, ObjectionUseCase useCase, Match match, long playerId,
                           String player1Name, String player2Name) {
        super(owner, I18n.t("objection.title"), ModalityType.APPLICATION_MODAL);

        JPanel root = new JPanel(new BorderLayout(0, 16));
        root.setBorder(new EmptyBorder(20, 24, 20, 24));

        JLabel title = new JLabel(I18n.t("objection.title"));
        title.setFont(title.getFont().deriveFont(Font.BOLD, 18f));

        JLabel info = new JLabel("<html><b>R" + match.getRoundNumber() + "  ·  #" + match.getMatchOrder() + "</b><br>"
                + player1Name + " &nbsp;vs&nbsp; " + player2Name + "<br>"
                + I18n.t("score.score") + ": " + (match.getScoreText() == null ? "-" : match.getScoreText())
                + "</html>");
        info.setBorder(new EmptyBorder(0, 0, 12, 0));

        JLabel hint = new JLabel(I18n.t("objection.subtitle"));
        hint.setForeground(UIManager.getColor("Label.disabledForeground"));
        hint.setBorder(new EmptyBorder(0, 0, 8, 0));

        JTextArea reason = new JTextArea(5, 36);
        reason.setLineWrap(true);
        reason.setWrapStyleWord(true);
        JScrollPane reasonScroll = new JScrollPane(reason);

        JPanel center = new JPanel(new BorderLayout(0, 6));
        center.add(info, BorderLayout.NORTH);
        JPanel form = new JPanel(new BorderLayout(0, 4));
        form.add(hint, BorderLayout.NORTH);
        form.add(new JLabel(I18n.t("objection.reason") + ":"), BorderLayout.WEST);
        form.add(reasonScroll, BorderLayout.SOUTH);
        center.add(form, BorderLayout.CENTER);
        root.add(title, BorderLayout.NORTH);
        root.add(center, BorderLayout.CENTER);

        JPanel buttons = new JPanel(new FlowLayout(FlowLayout.RIGHT, 8, 0));
        JButton cancel = new JButton(I18n.t("common.cancel"));
        cancel.addActionListener(e -> dispose());
        JButton submit = new JButton(I18n.t("objection.submit"));
        submit.putClientProperty("JButton.buttonType", "default");
        submit.addActionListener(e -> {
            try {
                useCase.submit(match.getId(), playerId, reason.getText());
                submitted = true;
                dispose();
            } catch (Exception ex) {
                JOptionPane.showMessageDialog(this, ex.getMessage(),
                        I18n.t("common.error"), JOptionPane.ERROR_MESSAGE);
            }
        });
        buttons.add(cancel);
        buttons.add(submit);
        root.add(buttons, BorderLayout.SOUTH);

        getRootPane().setDefaultButton(submit);
        setContentPane(root);
        pack();
        setMinimumSize(new Dimension(480, getHeight()));
    }

    public boolean wasSubmitted() { return submitted; }
}
