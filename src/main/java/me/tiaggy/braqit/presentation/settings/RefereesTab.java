package me.tiaggy.braqit.presentation.settings;

import me.tiaggy.braqit.domain.i18n.I18n;
import me.tiaggy.braqit.domain.model.User;
import me.tiaggy.braqit.domain.usecase.RefereeUseCase;

import javax.swing.*;
import javax.swing.border.EmptyBorder;
import javax.swing.table.DefaultTableModel;
import javax.swing.table.TableColumn;
import java.awt.*;
import java.awt.datatransfer.StringSelection;
import java.util.List;

public class RefereesTab extends JPanel {

    private static final int COL_ID                = 0;
    private static final int COL_USERNAME          = 1;
    private static final int COL_INITIAL_PASSWORD  = 2;

    private final RefereeUseCase referees;
    private final DefaultTableModel model;
    private final JTable table;
    private final JButton copyButton;

    public RefereesTab(RefereeUseCase referees) {
        super(new BorderLayout(8, 8));
        this.referees = referees;
        setBorder(new EmptyBorder(16, 16, 16, 16));

        model = new DefaultTableModel(new Object[]{
                "#",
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
        add.addActionListener(e -> openAddDialog());
        south.add(add);
        JButton del = new JButton(I18n.t("common.delete"));
        del.addActionListener(e -> deleteSelected());
        south.add(del);
        add(south, BorderLayout.SOUTH);

        table.getSelectionModel().addListSelectionListener(e -> {
            if (e.getValueIsAdjusting()) return;
            String pw = selectedInitialPassword();
            copyButton.setEnabled(pw != null && !pw.isBlank());
        });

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
        List<User> all = referees.findAll();
        for (User u : all) {
            model.addRow(new Object[]{
                    u.getId(),
                    u.getUsername(),
                    u.getInitialPasswordPlaintext()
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
            referees.delete(id);
            refresh();
        }
    }

    private void openAddDialog() {
        JTextField name = new JTextField("", 24);
        JPanel form = new JPanel(new GridBagLayout());
        GridBagConstraints g = new GridBagConstraints();
        g.insets = new Insets(4, 4, 4, 4);
        g.fill = GridBagConstraints.HORIZONTAL;
        g.gridy = 0; g.gridx = 0; g.weightx = 0;
        form.add(new JLabel(I18n.t("player.field.name") + ":"), g);
        g.gridx = 1; g.weightx = 1;
        form.add(name, g);

        int ok = JOptionPane.showConfirmDialog(this, form, I18n.t("common.add"),
                JOptionPane.OK_CANCEL_OPTION, JOptionPane.PLAIN_MESSAGE);
        if (ok != JOptionPane.OK_OPTION) return;

        try {
            referees.create(name.getText().trim());
            refresh();
        } catch (Exception ex) {
            JOptionPane.showMessageDialog(this, ex.getMessage(),
                    I18n.t("common.error"), JOptionPane.ERROR_MESSAGE);
        }
    }
}
