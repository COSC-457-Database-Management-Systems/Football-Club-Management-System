package fcms.ui;

import java.awt.Component;
import java.awt.GridBagConstraints;
import java.awt.Insets;
import java.sql.SQLException;
import java.time.format.DateTimeParseException;
import javax.swing.JComboBox;
import javax.swing.JComponent;
import javax.swing.JFrame;
import javax.swing.JLabel;
import javax.swing.JOptionPane;
import javax.swing.JPanel;
import javax.swing.JTabbedPane;
import javax.swing.JTable;
import javax.swing.SwingUtilities;
import javax.swing.table.DefaultTableModel;
import java.util.function.ToIntFunction;

/** Main window. Each tab is one screen; every tab reloads from the database when opened. */
public class SwingApp extends JFrame {

    public SwingApp() {
        super("Football Club Scouting System");
        Theme.install(); // before any panel is built, so they all take the theme
        setDefaultCloseOperation(EXIT_ON_CLOSE);
        setSize(1280, 720);
        setLocationRelativeTo(null);

        PlayerSearchPanel players = new PlayerSearchPanel();
        ReportPanel reports = new ReportPanel();
        WatchlistPanel watchlist = new WatchlistPanel();
        RankingsPanel rankings = new RankingsPanel();

        JTabbedPane tabs = new JTabbedPane();
        Theme.styleTabs(tabs);
        tabs.addTab("Player Search", players);
        tabs.addTab("Scouting Reports", reports);
        tabs.addTab("Watchlist", watchlist);
        tabs.addTab("Player Rankings", rankings);
        tabs.addChangeListener(e -> {
            Component tab = tabs.getSelectedComponent();
            if (tab instanceof Refreshable r) {
                r.refresh();
            }
        });
        add(Theme.header(), java.awt.BorderLayout.NORTH);
        add(tabs, java.awt.BorderLayout.CENTER);
        players.refresh();
    }

    /** A screen that can reload its data from the database. */
    interface Refreshable {
        void refresh();
    }

    /** Shows a readable message instead of crashing when an operation fails. */
    static void showError(Component parent, Exception ex) {
        String message;
        if (ex instanceof SQLException sql) {
            String reason = switch (sql.getErrorCode()) {
                case 1062 -> "That record already exists (duplicate key).";
                case 1452 -> "The referenced player, scout or club does not exist.";
                case 1451 -> "This record is used by other records and cannot be deleted.";
                case 3819 -> "A value breaks a business rule.";
                case 1048 -> "A required field is missing.";
                case 1406 -> "A value is too long for its field.";
                default -> "The database rejected the operation.";
            };
            message = reason + "\n\nMySQL error " + sql.getErrorCode() + ": " + sql.getMessage();
        } else if (ex instanceof DateTimeParseException) {
            message = "Please enter a valid date, like Nov 12, 2026.";
        } else if (ex instanceof NumberFormatException) {
            message = "Please enter a whole number.";
        } else {
            message = ex.getMessage();
        }
        JOptionPane.showMessageDialog(parent, message, "Operation failed", JOptionPane.ERROR_MESSAGE);
    }

    static void showInfo(Component parent, String message) {
        JOptionPane.showMessageDialog(parent, message, "Success", JOptionPane.INFORMATION_MESSAGE);
    }

    static boolean confirm(Component parent, String message) {
        return JOptionPane.showConfirmDialog(parent, message, "Confirm", JOptionPane.YES_NO_OPTION)
            == JOptionPane.YES_OPTION;
    }

    /**
     * A table model the user cannot type into. Each column reports the type of its values,
     * so clicking a header sorts numbers as numbers (2, 9, 10) instead of as text (10, 2, 9).
     */
    static DefaultTableModel readOnlyModel(String... columns) {
        return new DefaultTableModel(columns, 0) {
            @Override
            public boolean isCellEditable(int row, int col) {
                return false;
            }

            @Override
            public Class<?> getColumnClass(int col) {
                for (int row = 0; row < getRowCount(); row++) {
                    Object value = getValueAt(row, col);
                    if (value != null) {
                        return value.getClass();
                    }
                }
                return Object.class;
            }
        };
    }

    /**
     * The selected row as an index into the panel's data list, or -1 if nothing is selected.
     * Needed because sorting changes the order rows are shown in, but not the list order.
     */
    static int selectedModelRow(JTable table) {
        int viewRow = table.getSelectedRow();
        return viewRow < 0 ? -1 : table.convertRowIndexToModel(viewRow);
    }

    /** Adds "label: field" as one row of a GridBagLayout form. */
    static void addRow(JPanel form, int row, String label, JComponent field) {
        GridBagConstraints c = new GridBagConstraints();
        c.insets = new Insets(3, 6, 3, 6);
        c.gridy = row;
        c.gridx = 0;
        c.anchor = GridBagConstraints.WEST;
        form.add(new JLabel(label), c);
        c.gridx = 1;
        c.fill = GridBagConstraints.HORIZONTAL;
        c.weightx = 1;
        form.add(field, c);
    }

    /** Selects the combo box item whose id matches. */
    static <T> void selectById(JComboBox<T> combo, int id, ToIntFunction<T> idOf) {
        for (int i = 0; i < combo.getItemCount(); i++) {
            if (idOf.applyAsInt(combo.getItemAt(i)) == id) {
                combo.setSelectedIndex(i);
                return;
            }
        }
    }

    static String required(String value, String fieldName) {
        if (value == null || value.isBlank()) {
            throw new IllegalArgumentException(fieldName + " is required.");
        }
        return value.trim();
    }

    public static void main(String[] args) {
        SwingUtilities.invokeLater(() -> new SwingApp().setVisible(true));
    }
}
