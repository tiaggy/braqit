package me.tiaggy.braqit.presentation.settings;

import me.tiaggy.braqit.domain.i18n.I18n;
import me.tiaggy.braqit.domain.model.AuditEntry;
import me.tiaggy.braqit.domain.usecase.AuditQueryUseCase;

import javax.swing.*;
import javax.swing.border.EmptyBorder;
import javax.swing.table.DefaultTableModel;
import java.awt.*;

public class ActivityTab extends JPanel {

    private final AuditQueryUseCase auditQuery;
    private final DefaultTableModel model;

    public ActivityTab(AuditQueryUseCase auditQuery) {
        super(new BorderLayout(0, 8));
        this.auditQuery = auditQuery;
        setBorder(new EmptyBorder(16, 16, 16, 16));

        model = new DefaultTableModel(new Object[]{
                I18n.t("audit.col.time"),
                I18n.t("audit.col.user"),
                I18n.t("audit.col.action"),
                I18n.t("audit.col.entity"),
                I18n.t("audit.col.details")
        }, 0) { @Override public boolean isCellEditable(int r, int c) { return false; } };
        JTable table = new JTable(model);
        table.getTableHeader().setReorderingAllowed(false);
        add(new JScrollPane(table), BorderLayout.CENTER);

        JButton refresh = new JButton(I18n.t("common.refresh"));
        refresh.addActionListener(e -> refresh());
        JPanel south = new JPanel(new FlowLayout(FlowLayout.RIGHT));
        south.add(refresh);
        add(south, BorderLayout.SOUTH);

        refresh();
    }

    public final void refresh() {
        model.setRowCount(0);
        for (AuditEntry a : auditQuery.findRecent(500)) {
            model.addRow(new Object[]{
                    a.getTimestamp(),
                    a.getUsername() == null ? "(system)" : a.getUsername(),
                    a.getAction(),
                    a.getEntity() == null ? "" : (a.getEntity()
                            + (a.getEntityId() == null ? "" : "#" + a.getEntityId())),
                    a.getDetails() == null ? "" : a.getDetails()
            });
        }
    }
}
