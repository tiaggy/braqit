package me.tiaggy.braqit.presentation.components;

import me.tiaggy.braqit.domain.i18n.I18n;
import me.tiaggy.braqit.domain.model.enums.TournamentStatus;

import javax.swing.*;
import javax.swing.border.EmptyBorder;
import java.awt.*;
import java.awt.event.MouseAdapter;
import java.awt.event.MouseEvent;
import java.util.function.Consumer;

public class StatusBadge extends JLabel {

    private boolean interactive = false;
    private Consumer<TournamentStatus> onChange;

    public StatusBadge(TournamentStatus status) {
        update(status);
        setBorder(new EmptyBorder(6, 14, 6, 14));
        setOpaque(true);
        setHorizontalAlignment(SwingConstants.CENTER);
        setFont(getFont().deriveFont(Font.BOLD, 12f));

        MouseAdapter handler = new MouseAdapter() {
            @Override public void mousePressed(MouseEvent e) {
                if (interactive && onChange != null && SwingUtilities.isLeftMouseButton(e)) {
                    showPopup();
                }
            }
        };
        addMouseListener(handler);
    }

    public void setInteractive(boolean interactive, Consumer<TournamentStatus> onChange) {
        this.interactive = interactive;
        this.onChange = onChange;
        setCursor(Cursor.getPredefinedCursor(interactive ? Cursor.HAND_CURSOR : Cursor.DEFAULT_CURSOR));
        setToolTipText(interactive ? I18n.t("status.click.to.change") : null);
    }

    public final void update(TournamentStatus status) {
        setText(I18n.t("status." + status.name()).toUpperCase() + (interactive ? "  ▾" : ""));
        Color bg, fg;
        switch (status) {
            case DRAFT        -> { bg = new Color(0xE5, 0xE7, 0xEB); fg = new Color(0x37, 0x41, 0x51); }
            case REGISTRATION -> { bg = new Color(0xDB, 0xEA, 0xFE); fg = new Color(0x1E, 0x3A, 0x8A); }
            case IN_PROGRESS  -> { bg = new Color(0xFE, 0xF3, 0xC7); fg = new Color(0x92, 0x40, 0x0E); }
            case FINISHED     -> { bg = new Color(0xD1, 0xFA, 0xE5); fg = new Color(0x06, 0x53, 0x37); }
            default           -> { bg = Color.LIGHT_GRAY;            fg = Color.DARK_GRAY;            }
        }
        setBackground(bg);
        setForeground(fg);
    }

    private void showPopup() {
        JPopupMenu menu = new JPopupMenu();
        for (TournamentStatus s : TournamentStatus.values()) {
            JMenuItem item = new JMenuItem(I18n.t("status." + s.name()));
            item.addActionListener(e -> onChange.accept(s));
            menu.add(item);
        }
        menu.show(this, 0, getHeight());
    }
}
