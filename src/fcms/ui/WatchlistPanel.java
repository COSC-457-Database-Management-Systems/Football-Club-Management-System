package fcms.ui;

import fcms.dao.PlayerDao;
import fcms.dao.ScoutDao;
import fcms.dao.WatchlistDao;
import fcms.model.Player;
import fcms.model.Scout;
import fcms.model.WatchlistEntry;

import java.awt.BorderLayout;
import java.awt.Color;
import java.awt.Dimension;
import java.awt.FlowLayout;
import java.awt.Font;
import java.awt.GridBagConstraints;
import java.awt.GridBagLayout;
import java.awt.Insets;
import java.util.ArrayList;
import java.util.List;
import java.util.Map;
import java.util.regex.Pattern;
import javax.swing.BorderFactory;
import javax.swing.ButtonGroup;
import javax.swing.JButton;
import javax.swing.JCheckBox;
import javax.swing.JComboBox;
import javax.swing.JComponent;
import javax.swing.JLabel;
import javax.swing.JPanel;
import javax.swing.JScrollPane;
import javax.swing.JSplitPane;
import javax.swing.JTable;
import javax.swing.JTextField;
import javax.swing.JToggleButton;
import javax.swing.ListSelectionModel;
import javax.swing.RowFilter;
import javax.swing.event.DocumentEvent;
import javax.swing.event.DocumentListener;
import javax.swing.table.DefaultTableModel;
import javax.swing.table.TableRowSorter;

/**
 * Screen for the watchlist table: add a player to a scout's watchlist, change its
 * priority, or remove it. The list also shows whether the scout has reported on the
 * player yet, so it doubles as each scout's to-do list.
 */
public class WatchlistPanel extends JPanel implements SwingApp.Refreshable {

    private static final String ALL = "All";
    private static final String REPORTED = "Yes";
    private static final String NOT_REPORTED = "Not yet";
    private static final int COL_SCOUT = 0;
    private static final int COL_PLAYER = 1;
    private static final int COL_PRIORITY = 4;
    private static final int COL_REPORTED = 6;

    private final WatchlistDao watchlistDao = new WatchlistDao();
    private final PlayerDao playerDao = new PlayerDao();
    private final ScoutDao scoutDao = new ScoutDao();

    // List
    private final DefaultTableModel tableModel = SwingApp.readOnlyModel(
        new String[] {"Scout", "Player", "Pos", "Club", "Priority", "Added", "Reported?"});
    private final JTable table = new JTable(tableModel);
    private final TableRowSorter<DefaultTableModel> sorter = new TableRowSorter<>(tableModel);
    private List<WatchlistEntry> entries = new ArrayList<>();

    // Filter bar (filters the rows already loaded; no new query)
    private final JTextField filterText = new JTextField(12);
    private final JComboBox<String> filterScout = new JComboBox<>();
    private final JComboBox<String> filterPriority = new JComboBox<>(new String[] {ALL, "High", "Medium", "Low"});
    private final JCheckBox onlyNotReported = new JCheckBox("Only not reported yet");
    private final JLabel countLabel = new JLabel(" ");

    // Editor
    private final JLabel editorTitle = new JLabel();
    private final JLabel editorHint = new JLabel();
    private final JComboBox<Scout> scout = new JComboBox<>();
    private final PlayerPicker player = new PlayerPicker();
    private final JToggleButton high = new JToggleButton("High");
    private final JToggleButton medium = new JToggleButton("Medium");
    private final JToggleButton low = new JToggleButton("Low");
    private final JButton addButton = Theme.button("Add", Theme.Kind.PRIMARY);
    private final JButton updateButton = Theme.button("Save priority", Theme.Kind.SAVE);
    private final JButton removeButton = Theme.button("Remove", Theme.Kind.DANGER);

    public WatchlistPanel() {
        super(new BorderLayout());
        add(buildFilterBar(), BorderLayout.NORTH);

        table.setSelectionMode(ListSelectionModel.SINGLE_SELECTION);
        table.setRowSorter(sorter); // click a column header to sort
        TableStyle.apply(table, 2, 4, 5, 6); // centered: Pos, Priority, Added, Reported?
        TableStyle.widths(table, 135, 170, 55, 135, 90, 125, 100);
        TableStyle.colorValues(table, COL_PRIORITY, TableStyle.PRIORITY_COLORS);
        TableStyle.colorValues(table, COL_REPORTED, Map.of(
            REPORTED, TableStyle.GREEN,
            NOT_REPORTED, TableStyle.ORANGE));
        table.getSelectionModel().addListSelectionListener(e -> {
            if (!e.getValueIsAdjusting()) {
                fillForm();
            }
        });

        // The count sits under the list, its right edge lined up with the list's.
        JPanel list = new JPanel(new BorderLayout(0, 4));
        list.add(new JScrollPane(table), BorderLayout.CENTER);
        JPanel countRow = new JPanel(new BorderLayout());
        countRow.add(countLabel, BorderLayout.EAST);
        list.add(countRow, BorderLayout.SOUTH);
        JSplitPane split = new JSplitPane(JSplitPane.HORIZONTAL_SPLIT, list, buildEditor());
        split.setResizeWeight(1.0); // extra width goes to the list
        split.setBorder(null);
        add(split, BorderLayout.CENTER);
        clearForm();
    }

    private JPanel buildFilterBar() {
        JPanel bar = new JPanel(new FlowLayout(FlowLayout.LEFT, 8, 6));
        bar.add(new JLabel("Find player"));
        bar.add(filterText);
        bar.add(new JLabel("Scout"));
        bar.add(filterScout);
        bar.add(new JLabel("Priority"));
        bar.add(filterPriority);
        bar.add(onlyNotReported);

        filterText.getDocument().addDocumentListener(new DocumentListener() {
            @Override public void insertUpdate(DocumentEvent e) { applyFilter(); }
            @Override public void removeUpdate(DocumentEvent e) { applyFilter(); }
            @Override public void changedUpdate(DocumentEvent e) { applyFilter(); }
        });
        filterScout.addActionListener(e -> applyFilter());
        filterPriority.addActionListener(e -> applyFilter());
        onlyNotReported.addActionListener(e -> applyFilter());
        return bar;
    }

    private JPanel buildEditor() {
        JPanel form = new JPanel(new GridBagLayout());
        form.setBorder(BorderFactory.createEmptyBorder(4, 4, 4, 4));

        editorTitle.setFont(editorTitle.getFont().deriveFont(Font.BOLD, 15f));
        editorHint.setForeground(TableStyle.MUTED);
        GridBagConstraints c = new GridBagConstraints();
        c.gridx = 0;
        c.gridy = 0;
        c.gridwidth = 2;
        c.anchor = GridBagConstraints.WEST;
        c.insets = new Insets(2, 6, 2, 6);
        form.add(editorTitle, c);
        c.gridy = 1;
        c.insets = new Insets(0, 6, 10, 6);
        form.add(editorHint, c);

        // Priority as three buttons: one click instead of a drop-down.
        ButtonGroup priorityGroup = new ButtonGroup();
        JPanel priorityButtons = new JPanel(new FlowLayout(FlowLayout.LEFT, 4, 0));
        for (JToggleButton b : new JToggleButton[] {high, medium, low}) {
            priorityGroup.add(b);
            priorityButtons.add(b);
        }
        high.setForeground(TableStyle.PRIORITY_COLORS.get("High"));
        medium.setForeground(TableStyle.PRIORITY_COLORS.get("Medium"));
        low.setForeground(TableStyle.PRIORITY_COLORS.get("Low"));

        // Keep the drop-downs from asking for the width of their longest item; they still
        // stretch to fill the editor.
        scout.setPreferredSize(new Dimension(240, scout.getPreferredSize().height));
        addField(form, 2, "Scout", scout);
        addField(form, 3, "Player", player);
        addField(form, 4, "Priority", priorityButtons);

        JButton newButton = Theme.button("New entry", Theme.Kind.SECONDARY);
        addButton.addActionListener(e -> addEntry());
        updateButton.addActionListener(e -> updateEntry());
        removeButton.addActionListener(e -> removeEntry());
        newButton.addActionListener(e -> table.clearSelection());

        JPanel buttons = new JPanel(new FlowLayout(FlowLayout.LEFT, 4, 0));
        buttons.add(addButton);
        buttons.add(updateButton);
        buttons.add(removeButton);
        buttons.add(newButton);
        c = new GridBagConstraints();
        c.gridx = 0;
        c.gridy = 5;
        c.gridwidth = 2;
        c.anchor = GridBagConstraints.WEST;
        c.insets = new Insets(12, 2, 2, 2);
        form.add(buttons, c);

        // Push everything to the top of the editor.
        c = new GridBagConstraints();
        c.gridy = 6;
        c.weighty = 1;
        form.add(new JPanel(), c);

        form.setMinimumSize(new Dimension(380, form.getPreferredSize().height));
        form.setPreferredSize(new Dimension(460, form.getPreferredSize().height));
        return form;
    }

    private static void addField(JPanel form, int row, String label, JComponent field) {
        GridBagConstraints c = new GridBagConstraints();
        c.gridy = row;
        c.insets = new Insets(5, 6, 5, 6);
        c.gridx = 0;
        c.anchor = GridBagConstraints.WEST;
        form.add(new JLabel(label), c);
        c.gridx = 1;
        c.weightx = 1;
        c.fill = GridBagConstraints.HORIZONTAL;
        form.add(field, c);
    }

    @Override
    public void refresh() {
        try {
            String chosenScoutFilter = (String) filterScout.getSelectedItem();
            scout.removeAllItems();
            filterScout.removeAllItems();
            filterScout.addItem(ALL);
            for (Scout s : scoutDao.findAll()) {
                scout.addItem(s);
                filterScout.addItem(s.toString());
            }
            filterScout.setSelectedItem(chosenScoutFilter == null ? ALL : chosenScoutFilter);
            player.setPlayers(playerDao.findAll());

            entries = watchlistDao.findAll();
            tableModel.setRowCount(0);
            for (WatchlistEntry w : entries) {
                tableModel.addRow(new Object[] {
                    w.scoutName(), w.playerName(), w.position(), w.clubName(), w.priority(),
                    w.dateAdded(), w.reported() ? REPORTED : NOT_REPORTED});
            }
            applyFilter();
            clearForm();
        } catch (Exception ex) {
            SwingApp.showError(this, ex);
        }
    }

    /** Shows only the rows that match the filter bar. */
    private void applyFilter() {
        List<RowFilter<Object, Object>> filters = new ArrayList<>();
        String text = filterText.getText().trim();
        if (!text.isEmpty()) {
            filters.add(RowFilter.regexFilter("(?i)" + Pattern.quote(text), COL_PLAYER));
        }
        String chosenScout = (String) filterScout.getSelectedItem();
        if (chosenScout != null && !ALL.equals(chosenScout)) {
            filters.add(RowFilter.regexFilter("^" + Pattern.quote(chosenScout) + "$", COL_SCOUT));
        }
        String chosenPriority = (String) filterPriority.getSelectedItem();
        if (chosenPriority != null && !ALL.equals(chosenPriority)) {
            filters.add(RowFilter.regexFilter("^" + chosenPriority + "$", COL_PRIORITY));
        }
        if (onlyNotReported.isSelected()) {
            filters.add(RowFilter.regexFilter("^" + NOT_REPORTED + "$", COL_REPORTED));
        }
        sorter.setRowFilter(filters.isEmpty() ? null : RowFilter.andFilter(filters));
        countLabel.setText("Showing " + table.getRowCount() + " of " + entries.size() + " entries");
    }

    private void addEntry() {
        try {
            Scout s = (Scout) scout.getSelectedItem();
            Player p = player.getSelectedPlayer();
            if (s == null || p == null) {
                throw new IllegalArgumentException("Choose a scout and a player (the search may match nobody).");
            }
            watchlistDao.insert(s.scoutId(), p.playerId(), selectedPriority());
            refresh();
            SwingApp.showInfo(this, p + " added to " + s + "'s watchlist.");
        } catch (Exception ex) {
            SwingApp.showError(this, ex);
        }
    }

    private void updateEntry() {
        try {
            WatchlistEntry w = selectedEntry();
            watchlistDao.updatePriority(w.scoutId(), w.playerId(), selectedPriority());
            refresh();
            SwingApp.showInfo(this, "Priority updated.");
        } catch (Exception ex) {
            SwingApp.showError(this, ex);
        }
    }

    private void removeEntry() {
        try {
            WatchlistEntry w = selectedEntry();
            if (!SwingApp.confirm(this, "Remove " + w.playerName() + " from " + w.scoutName() + "'s watchlist?")) {
                return;
            }
            watchlistDao.delete(w.scoutId(), w.playerId());
            refresh();
            SwingApp.showInfo(this, "Removed from watchlist.");
        } catch (Exception ex) {
            SwingApp.showError(this, ex);
        }
    }

    private WatchlistEntry selectedEntry() {
        int row = SwingApp.selectedModelRow(table);
        if (row < 0) {
            throw new IllegalArgumentException("Select a watchlist entry in the list first.");
        }
        return entries.get(row);
    }

    private String selectedPriority() {
        return high.isSelected() ? "High" : low.isSelected() ? "Low" : "Medium";
    }

    private void selectPriority(String priority) {
        high.setSelected("High".equals(priority));
        medium.setSelected("Medium".equals(priority));
        low.setSelected("Low".equals(priority));
    }

    /**
     * Editing an existing entry: only the priority can change, because the scout and
     * player together are the entry's primary key.
     */
    private void fillForm() {
        int row = SwingApp.selectedModelRow(table);
        if (row < 0) {
            clearForm();
            return;
        }
        WatchlistEntry w = entries.get(row);
        editorTitle.setText("Edit entry");
        editorHint.setText("Added " + TableStyle.DATE_FORMAT.format(w.dateAdded())
            + (w.reported() ? " · already reported on" : " · no report yet"));
        SwingApp.selectById(scout, w.scoutId(), Scout::scoutId);
        player.selectPlayer(w.playerId());
        scout.setEnabled(false);
        player.setEnabled(false);
        selectPriority(w.priority());
        addButton.setEnabled(false);
        updateButton.setEnabled(true);
        removeButton.setEnabled(true);
    }

    /** Resets the editor for adding a new entry (added today, priority Medium). */
    private void clearForm() {
        editorTitle.setText("Add to watchlist");
        editorHint.setText("Pick a scout and a player; the date added is today.");
        scout.setEnabled(true);
        player.setEnabled(true);
        if (scout.getItemCount() > 0) {
            scout.setSelectedIndex(0);
        }
        player.reset();
        selectPriority("Medium");
        addButton.setEnabled(true);
        updateButton.setEnabled(false);
        removeButton.setEnabled(false);
    }
}
