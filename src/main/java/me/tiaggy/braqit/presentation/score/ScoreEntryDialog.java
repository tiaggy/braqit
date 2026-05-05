package me.tiaggy.braqit.presentation.score;

import me.tiaggy.braqit.domain.i18n.I18n;
import me.tiaggy.braqit.domain.model.Match;
import me.tiaggy.braqit.domain.model.User;
import me.tiaggy.braqit.domain.model.enums.Sport;
import me.tiaggy.braqit.domain.usecase.ScoringUseCase;

import javax.swing.*;
import javax.swing.border.EmptyBorder;
import java.awt.*;
import java.util.Map;

/**
 * Modal popup that lets the user record a score for a match. Opens from
 * {@link me.tiaggy.braqit.presentation.tournament.TournamentDetailPanel} when an
 * uncompleted match cell is clicked.
 */
public class ScoreEntryDialog extends JDialog {

    private final ScoringUseCase scoring;
    private final Match match;
    private final User caller;
    private boolean submitted;

    private JTextField scoreField;
    private JComboBox<String> winnerCombo;
    private JLabel matchInfo;

    public ScoreEntryDialog(Window owner, ScoringUseCase scoring, Match match,
                            Map<Long, String> playerNames, User caller, Sport sport) {
        super(owner, I18n.t("score.title"), ModalityType.APPLICATION_MODAL);
        this.scoring = scoring;
        this.match = match;
        this.caller = caller;

        String p1 = playerNames.getOrDefault(match.getPlayer1Id(), "?");
        String p2 = playerNames.getOrDefault(match.getPlayer2Id(), "?");

        JPanel root = new JPanel(new BorderLayout(0, 16));
        root.setBorder(new EmptyBorder(20, 24, 20, 24));

        JLabel title = new JLabel(I18n.t("score.title"));
        title.setFont(title.getFont().deriveFont(Font.BOLD, 18f));
        root.add(title, BorderLayout.NORTH);

        matchInfo = new JLabel("<html><b>R" + match.getRoundNumber() + "  ·  #" + match.getMatchOrder() + "</b><br>"
                + p1 + " &nbsp;&nbsp;vs&nbsp;&nbsp; " + p2 + "</html>");
        matchInfo.setBorder(new EmptyBorder(0, 0, 8, 0));

        JPanel form = new JPanel(new GridBagLayout());
        GridBagConstraints g = new GridBagConstraints();
        g.insets = new Insets(6, 6, 6, 6);
        g.fill = GridBagConstraints.HORIZONTAL;

        scoreField = new JTextField(10);
        scoreField.setText(match.getScoreText() == null ? "" : match.getScoreText());
        scoreField.putClientProperty("JTextField.placeholderText", placeholderFor(sport));
        scoreField.setToolTipText(tipFor(sport));
        winnerCombo = new JComboBox<>();
        winnerCombo.addItem(I18n.t("score.winner.auto"));
        if (match.getPlayer1Id() != null) winnerCombo.addItem(p1);
        if (match.getPlayer2Id() != null) winnerCombo.addItem(p2);
        winnerCombo.setToolTipText(I18n.t("score.tip.winner"));

        addPair(form, g, 0, I18n.t("score.score"), scoreField);
        addPair(form, g, 1, I18n.t("score.winner"), winnerCombo);

        JLabel tipLabel = new JLabel("<html><div style='width:340px'>"
                + tipFor(sport) + "<br><i>" + I18n.t("score.tip.winner") + "</i></div></html>");
        tipLabel.setForeground(UIManager.getColor("Label.disabledForeground"));
        tipLabel.setBorder(new EmptyBorder(8, 6, 0, 6));

        JPanel center = new JPanel(new BorderLayout(0, 8));
        center.add(matchInfo, BorderLayout.NORTH);
        center.add(form, BorderLayout.CENTER);
        center.add(tipLabel, BorderLayout.SOUTH);
        root.add(center, BorderLayout.CENTER);

        JPanel btns = new JPanel(new FlowLayout(FlowLayout.RIGHT, 8, 0));
        JButton cancel = new JButton(I18n.t("common.cancel"));
        cancel.addActionListener(e -> dispose());
        JButton submit = new JButton(I18n.t("score.submit"));
        submit.putClientProperty("JButton.buttonType", "default");
        submit.addActionListener(e -> submit());
        btns.add(cancel);
        btns.add(submit);
        root.add(btns, BorderLayout.SOUTH);

        getRootPane().setDefaultButton(submit);
        setContentPane(root);
        pack();
        setMinimumSize(new Dimension(440, getHeight()));
    }

    public boolean wasSubmitted() { return submitted; }

    private void submit() {
        try {
            String text = scoreField.getText();
            int idx = winnerCombo.getSelectedIndex();
            Long winner = null;
            if (idx == 1) winner = match.getPlayer1Id();
            else if (idx == 2) winner = match.getPlayer2Id();
            scoring.recordScore(match.getId(), text, winner, caller);
            submitted = true;
            dispose();
        } catch (IllegalArgumentException ex) {
            JOptionPane.showMessageDialog(this, I18n.t("score.invalid") + "\n" + ex.getMessage(),
                    I18n.t("common.error"), JOptionPane.ERROR_MESSAGE);
        } catch (Exception ex) {
            JOptionPane.showMessageDialog(this, ex.getMessage(),
                    I18n.t("common.error"), JOptionPane.ERROR_MESSAGE);
        }
    }

    private static String placeholderFor(Sport sport) {
        if (sport == null) return "1-0  ·  0-1  ·  1/2-1/2  ·  21:15";
        return switch (sport) {
            case CHESS    -> "1-0  ·  0-1  ·  1/2-1/2";
            case FOOTBALL -> "2-1  ·  0-0  ·  3-2";
            case TENNIS   -> "6-4  ·  7-5";
            case OTHER    -> "21:15  ·  3-2";
        };
    }

    private static String tipFor(Sport sport) {
        String key = sport == null ? "score.tip.other" : "score.tip." + sport.name().toLowerCase();
        return I18n.t(key);
    }

    private void addPair(JPanel p, GridBagConstraints g, int y, String label, JComponent comp) {
        g.gridy = y; g.gridx = 0; g.weightx = 0;
        p.add(new JLabel(label + ":"), g);
        g.gridx = 1; g.weightx = 1;
        p.add(comp, g);
    }
}
