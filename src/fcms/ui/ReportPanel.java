package fcms.ui;

import fcms.dao.PlayerDao;
import fcms.dao.ScoutDao;
import fcms.dao.ScoutingReportDao;
import fcms.model.Player;
import fcms.model.Scout;
import fcms.model.ScoutingReport;

import java.awt.BorderLayout;
import java.awt.Color;
import java.awt.Dimension;
import java.awt.FlowLayout;
import java.awt.Font;
import java.awt.GridBagConstraints;
import java.awt.GridBagLayout;
import java.awt.Insets;
import java.time.LocalDate;
import java.time.ZoneId;
import java.util.ArrayList;
import java.util.Date;
import java.util.List;
import java.util.regex.Pattern;
import javax.swing.BorderFactory;
import javax.swing.JButton;
import javax.swing.JComboBox;
import javax.swing.JComponent;
import javax.swing.JLabel;
import javax.swing.JPanel;
import javax.swing.JScrollPane;
import javax.swing.JSpinner;
import javax.swing.JSplitPane;
import javax.swing.JTable;
import javax.swing.JTextArea;
import javax.swing.JTextField;
import javax.swing.ListSelectionModel;
import javax.swing.RowFilter;
import javax.swing.SpinnerDateModel;
import javax.swing.event.DocumentEvent;
import javax.swing.event.DocumentListener;
import javax.swing.table.DefaultTableModel;
import javax.swing.table.TableRowSorter;

/**
 * CRUD screen for the scouting_report table.
 * Left: the report list (a JOIN with player and scout) with a filter bar.
 * Right: an editor for a new report or the selected one.
 */
public class ReportPanel extends JPanel implements SwingApp.Refreshable {

    private static final String ALL = "All";
    private static final int COL_PLAYER = 2;
    private static final int COL_SCOUT = 3;
    private static final int COL_STATUS = 5;

    private final ScoutingReportDao reportDao = new ScoutingReportDao();
    private final PlayerDao playerDao = new PlayerDao();
    private final ScoutDao scoutDao = new ScoutDao();

    // Report list
    private final DefaultTableModel tableModel = SwingApp.readOnlyModel(
        new String[] {"ID", "Match date", "Player", "Scout", "Rating", "Status"});
    private final JTable table = new JTable(tableModel);
    private final TableRowSorter<DefaultTableModel> sorter = new TableRowSorter<>(tableModel);
    private List<ScoutingReport> reports = new ArrayList<>();

    // Filter bar (filters the rows already loaded; no new query)
    private final JTextField filterText = new JTextField(14);
    private final JComboBox<String> filterStatus = new JComboBox<>(new String[] {ALL, "Draft", "Submitted", "Reviewed"});
    private final JComboBox<String> filterScout = new JComboBox<>();
    private final JLabel countLabel = new JLabel(" ");

    // Editor
    private final JLabel editorTitle = new JLabel();
    private final PlayerPicker player = new PlayerPicker();
    private final JComboBox<Scout> scout = new JComboBox<>();
    private final JSpinner matchDate = new JSpinner(new SpinnerDateModel());
    // Rating is a text field on purpose: the database CHECK (1-10) does the validation,
    // so entering 11 demonstrates the constraint error.
    private final JTextField rating = new JTextField(4);
    private final JComboBox<String> status = new JComboBox<>(new String[] {"Draft", "Submitted", "Reviewed"});
    private final JTextArea positiveNotes = new JTextArea(5, 24);
    private final JTextArea negativeNotes = new JTextArea(5, 24);
    private final JButton addButton = Theme.button("Add report", Theme.Kind.PRIMARY);
    private final JButton updateButton = Theme.button("Save changes", Theme.Kind.SAVE);
    private final JButton deleteButton = Theme.button("Delete", Theme.Kind.DANGER);

    public ReportPanel() {
        super(new BorderLayout());
        add(buildFilterBar(), BorderLayout.NORTH);

        table.setSelectionMode(ListSelectionModel.SINGLE_SELECTION);
        table.setRowSorter(sorter); // click a column header to sort
        TableStyle.apply(table, 0, 1, 4, 5); // centered: ID, Match date, Rating, Status
        TableStyle.widths(table, 45, 125, 165, 130, 60, 90);
        TableStyle.colorValues(table, 4, TableStyle.RATING_COLORS);
        TableStyle.colorValues(table, COL_STATUS, TableStyle.STATUS_COLORS);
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
        bar.add(new JLabel("Find player or scout"));
        bar.add(filterText);
        bar.add(new JLabel("Status"));
        bar.add(filterStatus);
        bar.add(new JLabel("Scout"));
        bar.add(filterScout);

        filterText.getDocument().addDocumentListener(new DocumentListener() {
            @Override public void insertUpdate(DocumentEvent e) { applyFilter(); }
            @Override public void removeUpdate(DocumentEvent e) { applyFilter(); }
            @Override public void changedUpdate(DocumentEvent e) { applyFilter(); }
        });
        filterStatus.addActionListener(e -> applyFilter());
        filterScout.addActionListener(e -> applyFilter());
        return bar;
    }

    private JPanel buildEditor() {
        JPanel form = new JPanel(new GridBagLayout());
        form.setBorder(BorderFactory.createEmptyBorder(4, 4, 4, 4));

        editorTitle.setFont(editorTitle.getFont().deriveFont(Font.BOLD, 15f));
        GridBagConstraints c = new GridBagConstraints();
        c.gridx = 0;
        c.gridy = 0;
        c.gridwidth = 2;
        c.anchor = GridBagConstraints.WEST;
        c.insets = new Insets(2, 6, 10, 6);
        form.add(editorTitle, c);

        matchDate.setEditor(new JSpinner.DateEditor(matchDate, TableStyle.DATE_PATTERN));
        matchDate.setToolTipText("Use the arrows to change the day, or type a date like Nov 12, 2026");

        positiveNotes.setLineWrap(true);
        positiveNotes.setWrapStyleWord(true);
        negativeNotes.setLineWrap(true);
        negativeNotes.setWrapStyleWord(true);

        int row = 1;
        addField(form, row++, "Player", player, true);
        addField(form, row++, "Scout", scout, true);
        addField(form, row++, "Match date", matchDate, false);
        addField(form, row++, "Rating (1-10)", rating, false);
        addField(form, row++, "Status", status, false);
        addField(form, row++, "Strengths", notesBox(positiveNotes, TableStyle.GREEN), true);
        addField(form, row++, "Weaknesses", notesBox(negativeNotes, TableStyle.RED), true);

        JButton clearButton = Theme.button("New report", Theme.Kind.SECONDARY);
        addButton.addActionListener(e -> addReport());
        updateButton.addActionListener(e -> updateReport());
        deleteButton.addActionListener(e -> deleteReport());
        clearButton.addActionListener(e -> table.clearSelection());

        JPanel buttons = new JPanel(new FlowLayout(FlowLayout.LEFT, 6, 0));
        buttons.add(addButton);
        buttons.add(updateButton);
        buttons.add(deleteButton);
        buttons.add(clearButton);
        c = new GridBagConstraints();
        c.gridx = 0;
        c.gridy = row++;
        c.gridwidth = 2;
        c.anchor = GridBagConstraints.WEST;
        c.insets = new Insets(10, 2, 2, 2);
        form.add(buttons, c);

        // Push everything to the top of the editor.
        c = new GridBagConstraints();
        c.gridy = row;
        c.weighty = 1;
        form.add(new JPanel(), c);

        // Keep the editor readable if the divider is dragged; its natural size is used otherwise.
        form.setMinimumSize(new Dimension(380, form.getPreferredSize().height));
        return form;
    }

    /** A notes text area with a thin colored line on its left, so strengths and weaknesses stand apart. */
    private static JScrollPane notesBox(JTextArea area, Color accent) {
        JScrollPane scroll = new JScrollPane(area);
        scroll.setBorder(BorderFactory.createCompoundBorder(
            BorderFactory.createMatteBorder(0, 3, 0, 0, accent),
            BorderFactory.createLineBorder(new Color(200, 205, 212))));
        return scroll;
    }

    /** Adds "label  field" to the editor; wide fields stretch, short ones keep their natural size. */
    private static void addField(JPanel form, int row, String label, JComponent field, boolean wide) {
        GridBagConstraints c = new GridBagConstraints();
        c.gridy = row;
        c.insets = new Insets(4, 6, 4, 6);
        c.gridx = 0;
        c.anchor = GridBagConstraints.NORTHWEST;
        form.add(new JLabel(label), c);
        c.gridx = 1;
        c.weightx = 1;
        c.anchor = GridBagConstraints.WEST;
        c.fill = wide ? GridBagConstraints.HORIZONTAL : GridBagConstraints.NONE;
        form.add(field, c);
    }

    @Override
    public void refresh() {
        try {
            player.setPlayers(playerDao.findAll());

            String chosenScoutFilter = (String) filterScout.getSelectedItem();
            scout.removeAllItems();
            filterScout.removeAllItems();
            filterScout.addItem(ALL);
            for (Scout s : scoutDao.findAll()) {
                scout.addItem(s);
                filterScout.addItem(s.toString());
            }
            filterScout.setSelectedItem(chosenScoutFilter == null ? ALL : chosenScoutFilter);

            reports = reportDao.findAll();
            tableModel.setRowCount(0);
            for (ScoutingReport r : reports) {
                tableModel.addRow(new Object[] {
                    r.reportId(), r.matchDate(), r.playerName(), r.scoutName(), r.rating(), r.status()});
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
            filters.add(RowFilter.regexFilter("(?i)" + Pattern.quote(text), COL_PLAYER, COL_SCOUT));
        }
        String chosenStatus = (String) filterStatus.getSelectedItem();
        if (chosenStatus != null && !ALL.equals(chosenStatus)) {
            filters.add(RowFilter.regexFilter("^" + Pattern.quote(chosenStatus) + "$", COL_STATUS));
        }
        String chosenScout = (String) filterScout.getSelectedItem();
        if (chosenScout != null && !ALL.equals(chosenScout)) {
            filters.add(RowFilter.regexFilter("^" + Pattern.quote(chosenScout) + "$", COL_SCOUT));
        }
        sorter.setRowFilter(filters.isEmpty() ? null : RowFilter.andFilter(filters));
        countLabel.setText("Showing " + table.getRowCount() + " of " + reports.size() + " reports");
    }

    private void addReport() {
        try {
            reportDao.insert(readForm(null));
            refresh();
            SwingApp.showInfo(this, "Report added.");
        } catch (Exception ex) {
            SwingApp.showError(this, ex);
        }
    }

    private void updateReport() {
        try {
            ScoutingReport selected = selectedReport();
            reportDao.update(readForm(selected.reportId()));
            refresh();
            SwingApp.showInfo(this, "Report " + selected.reportId() + " updated.");
        } catch (Exception ex) {
            SwingApp.showError(this, ex);
        }
    }

    private void deleteReport() {
        try {
            ScoutingReport selected = selectedReport();
            if (!SwingApp.confirm(this, "Delete report " + selected.reportId() + " on "
                    + selected.playerName() + "?")) {
                return;
            }
            reportDao.delete(selected.reportId());
            refresh();
            SwingApp.showInfo(this, "Report deleted.");
        } catch (Exception ex) {
            SwingApp.showError(this, ex);
        }
    }

    private ScoutingReport selectedReport() {
        int row = SwingApp.selectedModelRow(table);
        if (row < 0) {
            throw new IllegalArgumentException("Select a report in the list first.");
        }
        return reports.get(row);
    }

    private ScoutingReport readForm(Integer id) {
        Player p = player.getSelectedPlayer();
        Scout s = (Scout) scout.getSelectedItem();
        if (p == null) {
            throw new IllegalArgumentException("Choose a player: the search matched nobody.");
        }
        if (s == null) {
            throw new IllegalArgumentException("Choose a scout.");
        }
        return new ScoutingReport(
            id,
            p.playerId(),
            s.scoutId(),
            toLocalDate((Date) matchDate.getValue()),
            Integer.parseInt(SwingApp.required(rating.getText(), "Rating")),
            (String) status.getSelectedItem(),
            blankToNull(positiveNotes.getText()),
            blankToNull(negativeNotes.getText()),
            null,
            null);
    }

    private static String blankToNull(String s) {
        return s == null || s.isBlank() ? null : s.trim();
    }

    private static LocalDate toLocalDate(Date date) {
        return date.toInstant().atZone(ZoneId.systemDefault()).toLocalDate();
    }

    private static Date toDate(LocalDate date) {
        return Date.from(date.atStartOfDay(ZoneId.systemDefault()).toInstant());
    }

    private void fillForm() {
        int row = SwingApp.selectedModelRow(table);
        if (row < 0) {
            clearForm();
            return;
        }
        ScoutingReport r = reports.get(row);
        editorTitle.setText("Edit report #" + r.reportId());
        player.selectPlayer(r.playerId());
        SwingApp.selectById(scout, r.scoutId(), Scout::scoutId);
        matchDate.setValue(toDate(r.matchDate()));
        rating.setText(String.valueOf(r.rating()));
        status.setSelectedItem(r.status());
        positiveNotes.setText(r.positiveNotes() == null ? "" : r.positiveNotes());
        negativeNotes.setText(r.negativeNotes() == null ? "" : r.negativeNotes());
        addButton.setEnabled(false);
        updateButton.setEnabled(true);
        deleteButton.setEnabled(true);
    }

    /** Resets the editor for writing a new report (match date defaults to today). */
    private void clearForm() {
        editorTitle.setText("New report");
        player.reset();
        if (scout.getItemCount() > 0) {
            scout.setSelectedIndex(0);
        }
        matchDate.setValue(toDate(LocalDate.now()));
        rating.setText("");
        status.setSelectedIndex(0);
        positiveNotes.setText("");
        negativeNotes.setText("");
        addButton.setEnabled(true);
        updateButton.setEnabled(false);
        deleteButton.setEnabled(false);
    }
}
