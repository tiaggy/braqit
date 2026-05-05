package me.tiaggy.braqit.presentation.settings;

import me.tiaggy.braqit.domain.i18n.I18n;
import me.tiaggy.braqit.domain.model.Player;
import me.tiaggy.braqit.domain.model.User;
import me.tiaggy.braqit.domain.usecase.PlayerUseCase;
import me.tiaggy.braqit.domain.validation.Validators;

import javax.swing.*;
import javax.swing.border.EmptyBorder;
import javax.swing.event.ListSelectionListener;
import javax.swing.table.DefaultTableModel;
import javax.swing.table.TableColumn;
import java.awt.*;
import java.awt.datatransfer.StringSelection;
import java.util.List;
import java.util.Optional;

public class PlayersTab extends JPanel {

    private static final int COL_ID                = 0;
    private static final int COL_NAME              = 1;
    private static final int COL_COUNTRY           = 2;
    private static final int COL_USERNAME          = 3;
    private static final int COL_INITIAL_PASSWORD  = 4;

    private final PlayerUseCase players;
    private final DefaultTableModel model;
    private final JTable table;
    private final JButton copyButton;

    public PlayersTab(PlayerUseCase players) {
        super(new BorderLayout(8, 8));
        this.players = players;
        setBorder(new EmptyBorder(16, 16, 16, 16));

        model = new DefaultTableModel(new Object[]{
                "#",
                I18n.t("player.field.name"),
                I18n.t("player.field.country"),
                I18n.t("player.field.username"),
                I18n.t("player.field.initial.password")
        }, 0) { @Override public boolean isCellEditable(int r, int c) { return false; } };
        table = new JTable(model);
        table.getTableHeader().setReorderingAllowed(false);
        TableColumn pwCol = table.getColumnModel().getColumn(COL_INITIAL_PASSWORD);
        pwCol.setPreferredWidth(140);
        pwCol.setCellRenderer((tbl, value, isSelected, hasFocus, row, column) -> {
            JLabel l = new JLabel(value == null ? "—" : value.toString());
            l.setOpaque(true);
            l.setBackground(isSelected ? tbl.getSelectionBackground() : tbl.getBackground());
            l.setForeground(isSelected ? tbl.getSelectionForeground() : tbl.getForeground());
            l.setFont(new Font(Font.MONOSPACED, Font.PLAIN, 13));
            l.setBorder(new EmptyBorder(0, 6, 0, 6));
            return l;
        });
        add(new JScrollPane(table), BorderLayout.CENTER);

        JPanel south = new JPanel(new FlowLayout(FlowLayout.RIGHT, 8, 0));
        copyButton = new JButton(I18n.t("player.copy.password"));
        copyButton.setEnabled(false);
        copyButton.addActionListener(e -> copySelectedInitialPassword());
        south.add(copyButton);

        JButton add = new JButton(I18n.t("common.add"));
        add.addActionListener(e -> openEditor(null));
        south.add(add);
        JButton edit = new JButton(I18n.t("common.edit"));
        edit.addActionListener(e -> openEditor(selectedId()));
        south.add(edit);
        JButton del = new JButton(I18n.t("common.delete"));
        del.addActionListener(e -> deleteSelected());
        south.add(del);
        add(south, BorderLayout.SOUTH);

        ListSelectionListener selListener = e -> {
            if (e.getValueIsAdjusting()) return;
            String pw = selectedInitialPassword();
            copyButton.setEnabled(pw != null && !pw.isBlank());
        };
        table.getSelectionModel().addListSelectionListener(selListener);

        refresh();
    }

    private Long selectedId() {
        int row = table.getSelectedRow();
        if (row < 0) return null;
        return ((Number) model.getValueAt(row, COL_ID)).longValue();
    }

    private String selectedInitialPassword() {
        int row = table.getSelectedRow();
        if (row < 0) return null;
        Object v = model.getValueAt(row, COL_INITIAL_PASSWORD);
        return v == null ? null : v.toString();
    }

    private void copySelectedInitialPassword() {
        String pw = selectedInitialPassword();
        if (pw == null || pw.isBlank()) return;
        Toolkit.getDefaultToolkit().getSystemClipboard().setContents(new StringSelection(pw), null);
        JOptionPane.showMessageDialog(this, I18n.t("player.copy.password.done"),
                I18n.t("common.info"), JOptionPane.INFORMATION_MESSAGE);
    }

    private void refresh() {
        model.setRowCount(0);
        List<Player> all = players.findAll();
        for (Player p : all) {
            Optional<User> u = players.findUserForPlayer(p.getId());
            String username = u.map(User::getUsername).orElse("—");
            String initialPw = u.map(User::getInitialPasswordPlaintext).orElse(null);
            model.addRow(new Object[]{
                    p.getId(),
                    p.getFullName(),
                    p.getCountry() == null ? "" : p.getCountry(),
                    username,
                    initialPw
            });
        }
        copyButton.setEnabled(false);
    }

    private void deleteSelected() {
        Long id = selectedId();
        if (id == null) return;
        int ok = JOptionPane.showConfirmDialog(this, I18n.t("common.confirm") + "?",
                I18n.t("common.confirm"), JOptionPane.YES_NO_OPTION);
        if (ok == JOptionPane.YES_OPTION) {
            players.delete(id);
            refresh();
        }
    }

    private void openEditor(Long playerId) {
        Player current = playerId == null ? Player.builder().fullName("").build()
                                          : players.findById(playerId).orElse(Player.builder().fullName("").build());

        JTextField name    = new JTextField(current.getFullName(), 24);
        JTextField fide    = new JTextField(orEmpty(current.getFideId()), 12);
        JTextField country = new JTextField(orEmpty(current.getCountry()), 4);
        JTextField phone   = new JTextField(orEmpty(current.getPhone()), 16);
        JTextField iban    = new JTextField(orEmpty(current.getIban()), 28);

        JPanel form = new JPanel(new GridBagLayout());
        GridBagConstraints g = new GridBagConstraints();
        g.insets = new Insets(4, 4, 4, 4);
        g.fill = GridBagConstraints.HORIZONTAL;
        addPair(form, g, 0, I18n.t("player.field.name"),    name);
        addPair(form, g, 1, I18n.t("player.field.fide"),    fide);
        addPair(form, g, 2, I18n.t("player.field.country"), country);
        addPair(form, g, 3, I18n.t("player.field.phone"),   phone);
        addPair(form, g, 4, I18n.t("player.field.iban"),    iban);

        int ok = JOptionPane.showConfirmDialog(this, form,
                playerId == null ? I18n.t("common.add") : I18n.t("common.edit"),
                JOptionPane.OK_CANCEL_OPTION, JOptionPane.PLAIN_MESSAGE);
        if (ok != JOptionPane.OK_OPTION) return;

        try {
            String n = name.getText().trim();
            if (n.isBlank()) throw new IllegalArgumentException(I18n.t("player.field.name"));
            if (!Validators.isFideId(fide.getText().trim())) throw new IllegalArgumentException(I18n.t("player.invalid.fide"));
            if (!Validators.isCountry(country.getText().trim())) throw new IllegalArgumentException(I18n.t("player.invalid.country"));
            if (!Validators.isPhone(phone.getText().trim())) throw new IllegalArgumentException(I18n.t("player.invalid.phone"));
            if (!Validators.isIban(iban.getText().trim())) throw new IllegalArgumentException(I18n.t("player.invalid.iban"));

            current.setFullName(n);
            current.setFideId(blankToNull(fide.getText().trim()));
            current.setCountry(blankToNull(country.getText().trim().toUpperCase()));
            current.setPhone(blankToNull(phone.getText().trim()));
            current.setIban(blankToNull(iban.getText().trim()));
            players.save(current);
            refresh();
        } catch (Exception ex) {
            JOptionPane.showMessageDialog(this, ex.getMessage(), I18n.t("common.error"), JOptionPane.ERROR_MESSAGE);
        }
    }

    private static String orEmpty(String s) { return s == null ? "" : s; }
    private static String blankToNull(String s) { return s == null || s.isBlank() ? null : s; }

    private void addPair(JPanel p, GridBagConstraints g, int y, String label, JComponent comp) {
        g.gridy = y; g.gridx = 0; g.weightx = 0;
        p.add(new JLabel(label + ":"), g);
        g.gridx = 1; g.weightx = 1;
        p.add(comp, g);
    }
}
