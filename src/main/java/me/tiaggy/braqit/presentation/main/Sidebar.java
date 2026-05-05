package me.tiaggy.braqit.presentation.main;

import me.tiaggy.braqit.domain.i18n.I18n;
import me.tiaggy.braqit.domain.model.Tournament;
import me.tiaggy.braqit.domain.model.User;
import me.tiaggy.braqit.domain.model.enums.Role;

import javax.swing.*;
import javax.swing.border.EmptyBorder;
import java.awt.*;
import java.util.List;
import java.util.function.Consumer;

public class Sidebar extends JPanel {

    private final User user;
    private final Consumer<Long> onSelect;
    private final Runnable onCreate;

    private final DefaultListModel<TournamentItem> model = new DefaultListModel<>();
    private final JList<TournamentItem> list;
    private Long selectedId;
    private volatile boolean suppressSelectionEvents = false;

    public Sidebar(User user, Consumer<Long> onSelect, Runnable onCreate) {
        super(new BorderLayout());
        this.user = user;
        this.onSelect = onSelect;
        this.onCreate = onCreate;

        setPreferredSize(new Dimension(280, 100));
        applyThemeColors();

        JLabel header = new JLabel(I18n.t("menu.tournaments").toUpperCase());
        header.setFont(header.getFont().deriveFont(Font.BOLD, 11f));
        header.setForeground(UIManager.getColor("Label.disabledForeground"));
        header.setBorder(new EmptyBorder(16, 16, 8, 16));
        add(header, BorderLayout.NORTH);

        list = new JList<>(model);
        list.setSelectionMode(ListSelectionModel.SINGLE_SELECTION);
        list.setCellRenderer(new TournamentCellRenderer());
        list.setFixedCellHeight(56);
        list.addListSelectionListener(e -> {
            if (e.getValueIsAdjusting() || suppressSelectionEvents) return;
            TournamentItem sel = list.getSelectedValue();
            Long newId = sel == null ? null : sel.tournament.getId();
            if (java.util.Objects.equals(newId, selectedId)) return;
            selectedId = newId;
            onSelect.accept(selectedId);
        });
        JScrollPane scroll = new JScrollPane(list);
        scroll.setBorder(BorderFactory.createEmptyBorder());
        add(scroll, BorderLayout.CENTER);

        if (user.getRole() == Role.ORGANIZER) {
            JButton plus = new JButton("+   " + I18n.t("tournaments.new"));
            plus.setHorizontalAlignment(SwingConstants.LEFT);
            plus.setBorder(new EmptyBorder(12, 16, 12, 16));
            plus.putClientProperty("JButton.buttonType", "borderless");
            plus.addActionListener(e -> onCreate.run());
            add(plus, BorderLayout.SOUTH);
        }
    }

    @Override
    public void updateUI() {
        super.updateUI();
        applyThemeColors();
    }

    private void applyThemeColors() {
        Color sep = UIManager.getColor("Separator.foreground");
        if (sep == null) sep = UIManager.getColor("Component.borderColor");
        if (sep == null) sep = new Color(0xE5, 0xE7, 0xEB);
        setBorder(BorderFactory.createMatteBorder(0, 0, 0, 1, sep));
    }

    public void setTournaments(List<Tournament> tournaments) {
        suppressSelectionEvents = true;
        try {
            model.clear();
            for (Tournament t : tournaments) model.addElement(new TournamentItem(t));
            if (selectedId != null) {
                for (int i = 0; i < model.size(); i++) {
                    if (model.get(i).tournament.getId().equals(selectedId)) {
                        list.setSelectedIndex(i);
                        return;
                    }
                }
                selectedId = null;
            }
        } finally {
            suppressSelectionEvents = false;
        }
    }

    public Long getSelectedTournamentId() {
        return selectedId;
    }

    public void selectTournament(Long id) {
        if (id == null) {
            list.clearSelection();
            selectedId = null;
            return;
        }
        for (int i = 0; i < model.size(); i++) {
            if (model.get(i).tournament.getId().equals(id)) {
                list.setSelectedIndex(i);
                selectedId = id;
                return;
            }
        }
    }

    private record TournamentItem(Tournament tournament) {
        @Override public String toString() { return tournament.getName(); }
    }

    private static class TournamentCellRenderer extends JPanel implements ListCellRenderer<TournamentItem> {
        private final JLabel name  = new JLabel();
        private final JLabel meta  = new JLabel();
        private final JLabel dot   = new JLabel("●");

        TournamentCellRenderer() {
            super(new BorderLayout(8, 0));
            setBorder(new EmptyBorder(8, 16, 8, 16));
            JPanel text = new JPanel();
            text.setOpaque(false);
            text.setLayout(new BoxLayout(text, BoxLayout.Y_AXIS));
            name.setFont(name.getFont().deriveFont(Font.BOLD, 13f));
            meta.setFont(meta.getFont().deriveFont(Font.PLAIN, 11f));
            text.add(name);
            text.add(meta);
            add(dot,  BorderLayout.WEST);
            add(text, BorderLayout.CENTER);
        }

        @Override
        public Component getListCellRendererComponent(JList<? extends TournamentItem> list, TournamentItem v,
                                                       int index, boolean isSelected, boolean cellHasFocus) {
            name.setText(v.tournament.getName());
            meta.setText(I18n.t("sport." + v.tournament.getSport().name())
                    + " · " + I18n.t("status." + v.tournament.getStatus().name()));
            dot.setForeground(switch (v.tournament.getStatus()) {
                case DRAFT        -> new Color(0x9C, 0xA3, 0xAF);
                case REGISTRATION -> new Color(0x3B, 0x82, 0xF6);
                case IN_PROGRESS  -> new Color(0xF5, 0x9E, 0x0B);
                case FINISHED     -> new Color(0x10, 0xB9, 0x81);
            });
            if (isSelected) {
                setBackground(UIManager.getColor("List.selectionBackground"));
                setOpaque(true);
                name.setForeground(UIManager.getColor("List.selectionForeground"));
                meta.setForeground(UIManager.getColor("List.selectionForeground"));
            } else {
                setBackground(list.getBackground());
                setOpaque(false);
                name.setForeground(UIManager.getColor("List.foreground"));
                meta.setForeground(UIManager.getColor("Label.disabledForeground"));
            }
            return this;
        }
    }
}
