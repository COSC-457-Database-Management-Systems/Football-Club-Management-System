package fcms.ui;

import java.awt.Color;
import java.awt.Component;
import java.awt.Dimension;
import java.awt.Font;
import java.time.LocalDate;
import java.time.format.DateTimeFormatter;
import java.util.HashMap;
import java.util.HashSet;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import java.util.Set;
import javax.swing.BorderFactory;
import javax.swing.JLabel;
import javax.swing.JTable;
import javax.swing.RowSorter;
import javax.swing.SortOrder;
import javax.swing.SwingConstants;
import javax.swing.table.DefaultTableCellRenderer;
import javax.swing.table.TableCellRenderer;

/**
 * One consistent look for every table in the app: taller rows, striped background,
 * a bold header with a sort arrow, cell padding, and optional colored values.
 * The colors are drawn here rather than left to the operating system's look and feel,
 * so the tables look the same on macOS and Windows.
 */
final class TableStyle {

    static final Color HEADER_BACKGROUND = new Color(232, 237, 245);
    static final Color HEADER_TEXT = new Color(40, 50, 70);
    static final Color HEADER_LINE = new Color(190, 200, 215);
    static final Color STRIPE = new Color(246, 248, 252);
    static final Color GRID = new Color(228, 232, 238);
    static final Color SELECTION = new Color(200, 221, 247);

    // Value colors inside the tables and editors.
    static final Color GREEN = new Color(30, 140, 70);   // good: "Reviewed", ratings 8-10, strengths
    static final Color RED = new Color(200, 40, 40);     // weak: ratings 1-5, weaknesses, High
    static final Color ORANGE = new Color(200, 120, 0);  // Medium, "Not yet"
    static final Color BLUE = new Color(30, 100, 200);   // "Submitted"
    static final Color GRAY = new Color(120, 120, 120);  // "Draft", Low
    static final Color MUTED = new Color(100, 110, 105); // hint text
    static final Color DANGER = new Color(180, 30, 30);  // delete buttons

    static final Map<String, Color> STATUS_COLORS = Map.of(
        "Draft", GRAY,
        "Submitted", BLUE,
        "Reviewed", GREEN);

    static final Map<String, Color> PRIORITY_COLORS = Map.of(
        "High", RED,
        "Medium", ORANGE,
        "Low", GRAY);

    /** Report ratings: 8-10 green (strong), 6-7 default, 1-5 red (weak). */
    static final Map<String, Color> RATING_COLORS = Map.of(
        "10", GREEN, "9", GREEN, "8", GREEN,
        "5", RED, "4", RED, "3", RED, "2", RED, "1", RED);

    /** How dates are shown everywhere in the app, e.g. "Nov 12, 2026". */
    static final String DATE_PATTERN = "MMM d, yyyy";
    static final DateTimeFormatter DATE_FORMAT = DateTimeFormatter.ofPattern(DATE_PATTERN, Locale.ENGLISH);

    private static final String RENDERER_KEY = "fcms.cellRenderer";

    private TableStyle() {}

    /** Applies the shared style. The listed columns are centered (cells and header). */
    static void apply(JTable table, int... centeredColumns) {
        Set<Integer> centered = new HashSet<>();
        for (int col : centeredColumns) {
            centered.add(col);
        }

        table.setRowHeight(26);
        table.setShowVerticalLines(false);
        table.setShowHorizontalLines(true);
        table.setGridColor(GRID);
        table.setIntercellSpacing(new Dimension(0, 1));
        table.setFillsViewportHeight(true);
        table.setBackground(Color.WHITE);
        table.setSelectionBackground(SELECTION);
        table.setSelectionForeground(Color.BLACK);
        // Columns stay in place, so a column's position always matches its data.
        table.getTableHeader().setReorderingAllowed(false);

        CellRenderer cells = new CellRenderer(centered);
        table.setDefaultRenderer(Object.class, cells);
        table.setDefaultRenderer(Number.class, cells);
        table.setDefaultRenderer(Double.class, cells);
        table.putClientProperty(RENDERER_KEY, cells);

        table.getTableHeader().setDefaultRenderer(new HeaderRenderer(centered));
    }

    /** Sets preferred column widths in pixels, left to right. */
    static void widths(JTable table, int... widths) {
        for (int col = 0; col < widths.length; col++) {
            table.getColumnModel().getColumn(col).setPreferredWidth(widths[col]);
        }
    }

    /** Shows the values of one column in color, e.g. status or priority. Call after apply. */
    static void colorValues(JTable table, int column, Map<String, Color> colors) {
        ((CellRenderer) table.getClientProperty(RENDERER_KEY)).valueColors.put(column, colors);
    }

    /** Draws body cells: padding, stripes, alignment, 2-decimal doubles, colored values. */
    private static final class CellRenderer extends DefaultTableCellRenderer {
        private final Set<Integer> centered;
        private final Map<Integer, Map<String, Color>> valueColors = new HashMap<>();

        CellRenderer(Set<Integer> centered) {
            this.centered = centered;
        }

        @Override
        public Component getTableCellRendererComponent(JTable table, Object value, boolean selected,
                                                       boolean focused, int row, int col) {
            super.getTableCellRendererComponent(table, value, selected, false, row, col);
            setBorder(BorderFactory.createEmptyBorder(0, 8, 0, 8));
            setHorizontalAlignment(centered.contains(col) ? SwingConstants.CENTER : SwingConstants.LEADING);
            if (value instanceof Double d) {
                setText(String.format("%.2f", d));
            } else if (value instanceof LocalDate date) {
                // Only the display changes; the cell still holds a date, so sorting stays chronological.
                setText(DATE_FORMAT.format(date));
            }

            // This one component draws every cell, so reset everything each time.
            setFont(table.getFont());
            setForeground(Color.BLACK);
            Map<String, Color> colors = valueColors.get(col);
            if (colors != null && value != null && colors.containsKey(value.toString())) {
                setForeground(colors.get(value.toString()));
                setFont(table.getFont().deriveFont(Font.BOLD));
            }
            // Set the selection color here too: on macOS the table fades its own selection
            // color when it loses focus (e.g. while typing in the form below it).
            if (selected) {
                setBackground(SELECTION);
            } else {
                setBackground(row % 2 == 0 ? Color.WHITE : STRIPE);
            }
            return this;
        }
    }

    /** Draws header cells: bold text, tinted background, bottom line, and a sort arrow. */
    private static final class HeaderRenderer implements TableCellRenderer {
        private final Set<Integer> centered;
        private final JLabel label = new JLabel();

        HeaderRenderer(Set<Integer> centered) {
            this.centered = centered;
            label.setOpaque(true);
            label.setBackground(HEADER_BACKGROUND);
            label.setForeground(HEADER_TEXT);
            label.setBorder(BorderFactory.createCompoundBorder(
                BorderFactory.createMatteBorder(0, 0, 1, 1, HEADER_LINE),
                BorderFactory.createEmptyBorder(6, 8, 6, 8)));
        }

        @Override
        public Component getTableCellRendererComponent(JTable table, Object value, boolean selected,
                                                       boolean focused, int row, int col) {
            label.setFont(table.getFont().deriveFont(Font.BOLD));
            label.setHorizontalAlignment(centered.contains(col) ? SwingConstants.CENTER : SwingConstants.LEADING);
            label.setText(value + sortArrow(table, col));
            return label;
        }

        private static String sortArrow(JTable table, int col) {
            RowSorter<?> sorter = table.getRowSorter();
            if (sorter == null) {
                return "";
            }
            List<? extends RowSorter.SortKey> keys = sorter.getSortKeys();
            if (keys.isEmpty() || keys.get(0).getColumn() != table.convertColumnIndexToModel(col)) {
                return "";
            }
            return keys.get(0).getSortOrder() == SortOrder.DESCENDING ? "  ▼" : "  ▲";
        }
    }
}
