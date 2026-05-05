package me.tiaggy.braqit.presentation.tournament;

import me.tiaggy.braqit.domain.i18n.I18n;
import me.tiaggy.braqit.domain.model.Player;
import me.tiaggy.braqit.domain.model.Tournament;
import me.tiaggy.braqit.domain.model.User;
import me.tiaggy.braqit.domain.model.enums.Format;
import me.tiaggy.braqit.domain.model.enums.Sport;
import me.tiaggy.braqit.domain.model.enums.TournamentStatus;
import me.tiaggy.braqit.domain.usecase.PlayerUseCase;
import me.tiaggy.braqit.domain.usecase.TournamentUseCase;
import me.tiaggy.braqit.domain.validation.Validators;

import javax.swing.*;
import javax.swing.border.EmptyBorder;
import javax.swing.event.DocumentEvent;
import javax.swing.event.DocumentListener;
import java.awt.*;
import java.time.LocalDate;
import java.time.format.DateTimeParseException;
import java.util.HashSet;
import java.util.List;
import java.util.Set;
import java.util.function.Consumer;
import java.util.stream.Collectors;

public class TournamentEditPanel extends JPanel {

    private final User user;
    private final TournamentUseCase tournaments;
    private final PlayerUseCase players;
    private final Consumer<Tournament> onSaved;
    private final Runnable onCancel;
    private final Runnable onDeleted;

    private JButton deleteButton;

    private Tournament current;

    private JLabel titleLabel;
    private JTextField nameField;
    private JComboBox<Sport> sportCombo;
    private JComboBox<Format> formatCombo;
    private JTextField startField;
    private JTextField endField;
    private JTextField locationField;
    private JComboBox<TournamentStatus> statusCombo;

    private DefaultListModel<PlayerEntry> registeredModel;
    private DefaultListModel<PlayerEntry> availableModel;
    private JList<PlayerEntry> registeredList;
    private JList<PlayerEntry> availableList;
    private JTextField searchField;

    private DefaultListModel<RefereeEntry> assignedRefModel;
    private JList<RefereeEntry> assignedRefList;

    public TournamentEditPanel(User user, TournamentUseCase tournaments, PlayerUseCase players,
                               Consumer<Tournament> onSaved, Runnable onCancel, Runnable onDeleted) {
        super(new BorderLayout());
        this.user = user;
        this.tournaments = tournaments;
        this.players = players;
        this.onSaved = onSaved;
        this.onCancel = onCancel;
        this.onDeleted = onDeleted;
        setBorder(new EmptyBorder(24, 32, 24, 32));
        /* let FlatLaf paint default */

        titleLabel = sectionTitle(I18n.t("tournament.editor.title"));
        add(titleLabel, BorderLayout.NORTH);

        JPanel center = new JPanel(new BorderLayout(0, 16));
        center.setOpaque(false);
        center.add(buildForm(), BorderLayout.NORTH);
        JTabbedPane pickers = new JTabbedPane();
        pickers.addTab(I18n.t("tournament.players.registered"), buildPlayerPicker());
        pickers.addTab(I18n.t("tournament.referees.assigned"),  buildRefereePicker());
        center.add(pickers, BorderLayout.CENTER);
        add(center, BorderLayout.CENTER);

        add(buildButtons(), BorderLayout.SOUTH);
    }

    private JPanel buildRefereePicker() {
        JPanel root = new JPanel(new BorderLayout(8, 8));
        root.setOpaque(false);
        root.setBorder(new EmptyBorder(8, 0, 0, 0));

        assignedRefModel = new DefaultListModel<>();
        assignedRefList = new JList<>(assignedRefModel);
        root.add(new JScrollPane(assignedRefList), BorderLayout.CENTER);

        JPanel buttons = new JPanel(new FlowLayout(FlowLayout.RIGHT, 8, 0));
        JButton add = new JButton(I18n.t("tournament.referee.assign"));
        add.addActionListener(e -> assignRefereeDialog());
        buttons.add(add);
        JButton remove = new JButton(I18n.t("tournament.referee.unassign"));
        remove.addActionListener(e -> unassignSelectedReferee());
        buttons.add(remove);
        root.add(buttons, BorderLayout.SOUTH);
        return root;
    }

    private void assignRefereeDialog() {
        if (current == null || current.getId() == null) {
            JOptionPane.showMessageDialog(this, I18n.t("tournament.save.first"),
                    I18n.t("common.warning"), JOptionPane.WARNING_MESSAGE);
            return;
        }
        java.util.Set<Long> alreadyAssigned = new java.util.HashSet<>();
        for (int i = 0; i < assignedRefModel.size(); i++) alreadyAssigned.add(assignedRefModel.get(i).user.getId());
        java.util.List<RefereeEntry> available = tournaments.listAvailableReferees().stream()
                .filter(u -> u.getId() != null && !alreadyAssigned.contains(u.getId()))
                .map(RefereeEntry::new)
                .toList();
        if (available.isEmpty()) {
            JOptionPane.showMessageDialog(this, I18n.t("tournament.referee.none.available"),
                    I18n.t("common.info"), JOptionPane.INFORMATION_MESSAGE);
            return;
        }
        RefereeEntry[] arr = available.toArray(new RefereeEntry[0]);
        RefereeEntry chosen = (RefereeEntry) JOptionPane.showInputDialog(this,
                I18n.t("tournament.referee.pick"),
                I18n.t("tournament.referee.assign"),
                JOptionPane.QUESTION_MESSAGE, null, arr, arr[0]);
        if (chosen == null) return;
        tournaments.assignReferee(current.getId(), chosen.user.getId());
        refreshReferees();
    }

    private void unassignSelectedReferee() {
        if (current == null || current.getId() == null) return;
        RefereeEntry sel = assignedRefList.getSelectedValue();
        if (sel == null) return;
        tournaments.unassignReferee(current.getId(), sel.user.getId());
        refreshReferees();
    }

    private void refreshReferees() {
        assignedRefModel.clear();
        if (current == null || current.getId() == null) return;
        for (me.tiaggy.braqit.domain.model.User u : tournaments.listAssignedReferees(current.getId())) {
            assignedRefModel.addElement(new RefereeEntry(u));
        }
    }

    private JPanel buildForm() {
        JPanel form = new JPanel(new GridBagLayout());
        form.setOpaque(false);
        Color borderColor = UIManager.getColor("Component.borderColor");
        if (borderColor == null) borderColor = new Color(0xE5, 0xE7, 0xEB);
        form.setBorder(BorderFactory.createCompoundBorder(
                BorderFactory.createLineBorder(borderColor, 1, true),
                new EmptyBorder(16, 16, 16, 16)));

        GridBagConstraints g = new GridBagConstraints();
        g.insets = new Insets(6, 6, 6, 6);
        g.fill = GridBagConstraints.HORIZONTAL;

        nameField = new JTextField(28);
        sportCombo = new JComboBox<>(Sport.values());
        formatCombo = new JComboBox<>(Format.values());

        startField = new JTextField("2026-05-01", 12);
        endField = new JTextField("2026-05-08", 12);
        String dateHint = I18n.t("tournament.field.date.hint"); // "(YYYY-MM-DD)"
        String dateTooltip = I18n.t("tournament.field.date.tooltip");
        startField.putClientProperty("JTextField.placeholderText", "YYYY-MM-DD");
        endField.putClientProperty("JTextField.placeholderText",   "YYYY-MM-DD");
        startField.setToolTipText(dateTooltip);
        endField.setToolTipText(dateTooltip);

        locationField = new JTextField(28);
        statusCombo = new JComboBox<>(TournamentStatus.values());

        addPair(form, g, 0, I18n.t("tournament.field.name"), nameField);
        addPair(form, g, 1, I18n.t("tournament.field.sport"), sportCombo);
        addPair(form, g, 2, I18n.t("tournament.field.format"), formatCombo);
        addPair(form, g, 3, I18n.t("tournament.field.start") + "  " + dateHint, startField);
        addPair(form, g, 4, I18n.t("tournament.field.end")   + "  " + dateHint, endField);
        addPair(form, g, 5, I18n.t("tournament.field.location"), locationField);
        addPair(form, g, 6, I18n.t("tournament.field.status"), statusCombo);
        return form;
    }

    private JPanel buildPlayerPicker() {
        JPanel root = new JPanel(new GridLayout(1, 2, 16, 0));
        root.setOpaque(false);

        registeredModel = new DefaultListModel<>();
        registeredList = new JList<>(registeredModel);
        availableModel = new DefaultListModel<>();
        availableList = new JList<>(availableModel);

        JPanel left = new JPanel(new BorderLayout(4, 4));
        left.setOpaque(false);
        left.setBorder(BorderFactory.createTitledBorder(I18n.t("tournament.players.registered")));
        left.add(new JScrollPane(registeredList), BorderLayout.CENTER);

        JPanel right = new JPanel(new BorderLayout(4, 4));
        right.setOpaque(false);
        right.setBorder(BorderFactory.createTitledBorder(I18n.t("tournament.players.available")));
        searchField = new JTextField();
        searchField.putClientProperty("JTextField.placeholderText", I18n.t("common.search"));
        searchField.getDocument().addDocumentListener(new DocumentListener() {
            public void insertUpdate(DocumentEvent e)  { refreshAvailable(); }
            public void removeUpdate(DocumentEvent e)  { refreshAvailable(); }
            public void changedUpdate(DocumentEvent e) { refreshAvailable(); }
        });
        right.add(searchField, BorderLayout.NORTH);
        right.add(new JScrollPane(availableList), BorderLayout.CENTER);

        JPanel mid = new JPanel(new GridLayout(2, 1, 4, 4));
        mid.setOpaque(false);
        JButton addBtn = new JButton("←");
        JButton delBtn = new JButton("→");
        addBtn.setToolTipText(I18n.t("common.add"));
        delBtn.setToolTipText(I18n.t("common.remove"));
        addBtn.addActionListener(e -> moveToRegistered());
        delBtn.addActionListener(e -> moveToAvailable());
        mid.add(addBtn); mid.add(delBtn);

        JPanel center = new JPanel(new BorderLayout(8, 0));
        center.setOpaque(false);
        center.add(left, BorderLayout.CENTER);
        center.add(mid, BorderLayout.EAST);

        JPanel split = new JPanel(new GridLayout(1, 2, 16, 0));
        split.setOpaque(false);
        split.add(center);
        split.add(right);
        return split;
    }

    private JPanel buildButtons() {
        JPanel south = new JPanel(new BorderLayout());
        south.setOpaque(false);
        south.setBorder(new EmptyBorder(16, 0, 0, 0));

        JPanel left = new JPanel(new FlowLayout(FlowLayout.LEFT, 12, 8));
        left.setOpaque(false);
        deleteButton = new JButton(I18n.t("common.delete"));
        deleteButton.setForeground(new Color(0xB9, 0x1C, 0x1C));
        deleteButton.addActionListener(e -> deleteTournament());
        deleteButton.setVisible(false);
        left.add(deleteButton);

        JPanel right = new JPanel(new FlowLayout(FlowLayout.RIGHT, 12, 8));
        right.setOpaque(false);
        JButton cancel = new JButton(I18n.t("common.cancel"));
        cancel.addActionListener(e -> onCancel.run());
        right.add(cancel);

        JButton generate = new JButton(I18n.t("tournament.action.generate"));
        generate.addActionListener(e -> generate());
        right.add(generate);

        JButton save = new JButton(I18n.t("common.save"));
        save.putClientProperty("JButton.buttonType", "default");
        save.addActionListener(e -> save());
        right.add(save);

        south.add(left, BorderLayout.WEST);
        south.add(right, BorderLayout.EAST);
        return south;
    }

    private void deleteTournament() {
        if (current == null || current.getId() == null) return;
        int ok = JOptionPane.showConfirmDialog(this,
                String.format(I18n.t("tournaments.delete.confirm"), current.getName()),
                I18n.t("common.confirm"), JOptionPane.YES_NO_OPTION, JOptionPane.WARNING_MESSAGE);
        if (ok != JOptionPane.YES_OPTION) return;
        try {
            tournaments.delete(current.getId());
            current = null;
            onDeleted.run();
        } catch (Exception ex) {
            JOptionPane.showMessageDialog(this, ex.getMessage(),
                    I18n.t("common.error"), JOptionPane.ERROR_MESSAGE);
        }
    }

    public void load(Long id) {
        if (id == null) {
            current = Tournament.builder()
                    .name(I18n.t("tournament.field.name"))
                    .sport(Sport.CHESS)
                    .format(Format.SINGLE_ELIMINATION)
                    .status(TournamentStatus.DRAFT)
                    .startDate(LocalDate.now())
                    .endDate(LocalDate.now().plusDays(3))
                    .organizerUserId(user.getId())
                    .build();
            titleLabel.setText(I18n.t("tournament.new"));
        } else {
            current = tournaments.findById(id);
            titleLabel.setText(I18n.t("common.edit") + " · " + current.getName());
        }
        nameField.setText(current.getName());
        sportCombo.setSelectedItem(current.getSport());
        formatCombo.setSelectedItem(current.getFormat());
        startField.setText(current.getStartDate() == null ? "" : current.getStartDate().toString());
        endField.setText(current.getEndDate() == null ? "" : current.getEndDate().toString());
        locationField.setText(current.getLocation() == null ? "" : current.getLocation());
        statusCombo.setSelectedItem(current.getStatus());
        searchField.setText("");
        refreshLists();
        refreshReferees();
        deleteButton.setVisible(current != null && current.getId() != null);
    }

    private void refreshLists() {
        registeredModel.clear();
        availableModel.clear();
        if (current == null || current.getId() == null) return;
        Set<Long> registered = new HashSet<>();
        for (Player p : tournaments.registeredPlayers(current.getId())) {
            registeredModel.addElement(new PlayerEntry(p));
            registered.add(p.getId());
        }
        for (Player p : players.findAll()) {
            if (!registered.contains(p.getId())) availableModel.addElement(new PlayerEntry(p));
        }
    }

    private void refreshAvailable() {
        if (current == null || current.getId() == null) return;
        Set<Long> registered = new HashSet<>();
        for (int i = 0; i < registeredModel.size(); i++) registered.add(registeredModel.get(i).player.getId());
        availableModel.clear();
        String filter = searchField.getText();
        List<Player> candidates = players.findAll().stream()
                .filter(p -> !registered.contains(p.getId()))
                .filter(p -> Validators.containsCaseInsensitive(p.getFullName(), filter))
                .collect(Collectors.toList());
        for (Player p : candidates) availableModel.addElement(new PlayerEntry(p));
    }

    private void moveToRegistered() {
        if (current == null || current.getId() == null) {
            JOptionPane.showMessageDialog(this, I18n.t("tournament.save.first"), I18n.t("common.warning"), JOptionPane.WARNING_MESSAGE);
            return;
        }
        for (PlayerEntry e : availableList.getSelectedValuesList()) {
            int seed = registeredModel.size() + 1;
            tournaments.register(current.getId(), e.player.getId(), seed);
        }
        refreshLists();
    }

    private void moveToAvailable() {
        if (current == null || current.getId() == null) return;
        for (PlayerEntry e : registeredList.getSelectedValuesList()) {
            tournaments.unregister(current.getId(), e.player.getId());
        }
        refreshLists();
    }

    private void save() {
        try {
            String name = nameField.getText().trim();
            if (name.isBlank()) throw new IllegalArgumentException(I18n.t("tournament.field.name.required"));

            LocalDate start = parseDate(startField.getText(), I18n.t("tournament.field.start"));
            LocalDate end   = parseDate(endField.getText(),   I18n.t("tournament.field.end"));
            if (start != null && end != null && end.isBefore(start)) {
                throw new IllegalArgumentException(I18n.t("tournament.field.end.before.start"));
            }

            current.setName(name);
            current.setSport((Sport) sportCombo.getSelectedItem());
            current.setFormat((Format) formatCombo.getSelectedItem());
            current.setStartDate(start);
            current.setEndDate(end);
            current.setLocation(locationField.getText().trim());
            current.setStatus((TournamentStatus) statusCombo.getSelectedItem());
            long id = tournaments.createOrUpdate(current);
            current.setId(id);
            refreshLists();
            onSaved.accept(current);
        } catch (IllegalArgumentException ex) {
            JOptionPane.showMessageDialog(this, ex.getMessage(),
                    I18n.t("common.error"), JOptionPane.ERROR_MESSAGE);
        } catch (Exception ex) {
            JOptionPane.showMessageDialog(this,
                    I18n.t("common.error") + ": " + ex.getMessage(),
                    I18n.t("common.error"), JOptionPane.ERROR_MESSAGE);
        }
    }

    private void generate() {
        if (current == null || current.getId() == null) {
            JOptionPane.showMessageDialog(this, I18n.t("tournament.save.first"), I18n.t("common.warning"), JOptionPane.WARNING_MESSAGE);
            return;
        }
        try {
            int n = tournaments.generateMatches(current.getId());
            statusCombo.setSelectedItem(TournamentStatus.IN_PROGRESS);
            JOptionPane.showMessageDialog(this,
                    String.format(I18n.t("tournament.action.generated"), current.getName(), n),
                    I18n.t("common.info"), JOptionPane.INFORMATION_MESSAGE);
            onSaved.accept(current);
        } catch (Exception ex) {
            JOptionPane.showMessageDialog(this, ex.getMessage(), I18n.t("common.error"), JOptionPane.ERROR_MESSAGE);
        }
    }

    private LocalDate parseDate(String s, String fieldLabel) {
        if (s == null || s.isBlank()) return null;
        try { return LocalDate.parse(s.trim()); }
        catch (DateTimeParseException e) {
            throw new IllegalArgumentException(
                    String.format(I18n.t("tournament.field.date.invalid"), fieldLabel, s.trim()));
        }
    }

    private void addPair(JPanel p, GridBagConstraints g, int y, String label, JComponent comp) {
        g.gridy = y; g.gridx = 0; g.weightx = 0;
        JLabel l = new JLabel(label);
        l.setForeground(UIManager.getColor("Label.foreground"));
        p.add(l, g);
        g.gridx = 1; g.weightx = 1;
        p.add(comp, g);
    }

    private static JLabel sectionTitle(String text) {
        JLabel l = new JLabel(text);
        l.setFont(l.getFont().deriveFont(Font.BOLD, 22f));
        l.setBorder(new EmptyBorder(0, 0, 16, 0));
        return l;
    }

    private static class PlayerEntry {
        final Player player;
        PlayerEntry(Player p) { this.player = p; }
        @Override public String toString() {
            return player.getFullName() +
                    (player.getCountry() == null ? "" : "  ·  " + player.getCountry());
        }
    }

    private record RefereeEntry(me.tiaggy.braqit.domain.model.User user) {
        @Override public String toString() {
            return user.getUsername();
        }
    }
}
