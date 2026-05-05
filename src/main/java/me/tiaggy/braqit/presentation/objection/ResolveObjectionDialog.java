package me.tiaggy.braqit.presentation.objection;

import me.tiaggy.braqit.domain.i18n.I18n;
import me.tiaggy.braqit.domain.model.Match;
import me.tiaggy.braqit.domain.model.MatchObjection;
import me.tiaggy.braqit.domain.model.enums.ObjectionStatus;
import me.tiaggy.braqit.domain.usecase.ObjectionUseCase;

import javax.swing.*;
import javax.swing.border.EmptyBorder;
import java.awt.*;
import java.util.Map;

/** Organizer dialog: read the objection, then accept or reject with a note. */
public class ResolveObjectionDialog extends JDialog {

    private boolean resolved;

    public ResolveObjectionDialog(Window owner, ObjectionUseCase useCase, MatchObjection o, Match match,
                                   Map<Long, String> playerNames, long organizerUserId) {
        super(owner, I18n.t("objection.resolve.title"), ModalityType.APPLICATION_MODAL);

        JPanel root = new JPanel(new BorderLayout(0, 16));
        root.setBorder(new EmptyBorder(20, 24, 20, 24));

        JLabel title = new JLabel(I18n.t("objection.resolve.title"));
        title.setFont(title.getFont().deriveFont(Font.BOLD, 18f));
        root.add(title, BorderLayout.NORTH);

        String byPlayer = playerNames.getOrDefault(o.getPlayerId(), "#" + o.getPlayerId());
        String p1 = playerNames.getOrDefault(match.getPlayer1Id(), "?");
        String p2 = playerNames.getOrDefault(match.getPlayer2Id(), "?");

        JLabel info = new JLabel("<html><b>R" + match.getRoundNumber() + "  ·  #" + match.getMatchOrder() + "</b><br>"
                + p1 + " &nbsp;vs&nbsp; " + p2 + "<br>"
                + I18n.t("score.score") + ": " + (match.getScoreText() == null ? "-" : match.getScoreText()) + "<br><br>"
                + "<b>" + I18n.t("objection.by") + ":</b> " + byPlayer + "<br>"
                + "<b>" + I18n.t("objection.reason") + ":</b><br>"
                + escapeHtml(o.getReason() == null ? "-" : o.getReason())
                + "</html>");

        JTextArea note = new JTextArea(4, 36);
        note.setLineWrap(true);
        note.setWrapStyleWord(true);

        JPanel center = new JPanel(new BorderLayout(0, 12));
        center.add(info, BorderLayout.NORTH);
        JPanel notePanel = new JPanel(new BorderLayout(0, 4));
        notePanel.add(new JLabel(I18n.t("objection.resolve.note") + ":"), BorderLayout.NORTH);
        notePanel.add(new JScrollPane(note), BorderLayout.CENTER);
        center.add(notePanel, BorderLayout.CENTER);
        root.add(center, BorderLayout.CENTER);

        JPanel buttons = new JPanel(new FlowLayout(FlowLayout.RIGHT, 8, 0));
        JButton cancel = new JButton(I18n.t("common.cancel"));
        cancel.addActionListener(e -> dispose());
        JButton reject = new JButton(I18n.t("objection.reject"));
        reject.addActionListener(e -> resolve(useCase, o.getId(), false, organizerUserId, note.getText()));
        JButton accept = new JButton(I18n.t("objection.accept"));
        accept.putClientProperty("JButton.buttonType", "default");
        accept.addActionListener(e -> resolve(useCase, o.getId(), true,  organizerUserId, note.getText()));
        buttons.add(cancel);
        buttons.add(reject);
        buttons.add(accept);
        root.add(buttons, BorderLayout.SOUTH);

        if (o.getStatus() != ObjectionStatus.PENDING) {
            // Already resolved — show as read-only
            reject.setEnabled(false);
            accept.setEnabled(false);
            note.setText(o.getResolutionNote() == null ? "" : o.getResolutionNote());
            note.setEditable(false);
        }

        setContentPane(root);
        pack();
        setMinimumSize(new Dimension(520, getHeight()));
    }

    public boolean wasResolved() { return resolved; }

    private void resolve(ObjectionUseCase useCase, long objectionId, boolean accept, long organizerUserId, String note) {
        try {
            useCase.resolve(objectionId, accept, organizerUserId, note);
            resolved = true;
            dispose();
        } catch (Exception ex) {
            JOptionPane.showMessageDialog(this, ex.getMessage(),
                    I18n.t("common.error"), JOptionPane.ERROR_MESSAGE);
        }
    }

    private static String escapeHtml(String s) {
        return s.replace("&", "&amp;").replace("<", "&lt;").replace(">", "&gt;").replace("\n", "<br>");
    }
}
