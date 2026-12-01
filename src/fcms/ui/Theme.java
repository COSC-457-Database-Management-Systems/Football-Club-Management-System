package fcms.ui;

import java.awt.BorderLayout;
import java.awt.Color;
import java.awt.Cursor;
import java.awt.Dimension;
import java.awt.Font;
import java.awt.FontMetrics;
import java.awt.Graphics;
import java.awt.Graphics2D;
import java.awt.Insets;
import java.awt.Rectangle;
import java.awt.RenderingHints;
import javax.swing.BorderFactory;
import javax.swing.JButton;
import javax.swing.JComponent;
import javax.swing.JLabel;
import javax.swing.JPanel;
import javax.swing.JTabbedPane;
import javax.swing.UIManager;
import javax.swing.plaf.basic.BasicTabbedPaneUI;

/**
 * The look of the window around the tables: the header band, the tab bar, panel
 * backgrounds and buttons. The tables themselves are styled by {@link TableStyle}.
 */
final class Theme {

    static final Color INDIGO = new Color(0x2C2B73); // header band and tab bar
    static final Color SLATE = new Color(0x596678);  // secondary buttons
    static final Color MIST = new Color(0xDCE0E5);   // panel backgrounds, selected tab
    static final Color OLIVE = new Color(0x6F732F);  // main action buttons
    static final Color PINK = new Color(0xE56399);   // selected-tab underline, delete buttons

    /** What a button does decides its color. */
    enum Kind {
        PRIMARY(OLIVE),   // add, search: the screen's main action
        SAVE(INDIGO),     // save changes to the selected record
        DANGER(PINK),     // delete, remove
        SECONDARY(SLATE); // new, reset

        final Color color;

        Kind(Color color) {
            this.color = color;
        }
    }

    private Theme() {}

    /** Call once at startup, before any window is built. */
    static void install() {
        UIManager.put("Panel.background", MIST);
        UIManager.put("OptionPane.background", MIST);
        UIManager.put("CheckBox.background", MIST);
        UIManager.put("SplitPane.background", MIST);
        UIManager.put("TitledBorder.titleColor", INDIGO);
    }

    /** The band across the top of the window with the app's name. */
    static JPanel header() {
        JPanel band = new JPanel(new BorderLayout());
        band.setBackground(INDIGO);
        band.setBorder(BorderFactory.createEmptyBorder(12, 18, 6, 18));
        JLabel title = new JLabel("Football Club Scouting System");
        title.setForeground(Color.WHITE);
        title.setFont(title.getFont().deriveFont(Font.BOLD, 18f));
        band.add(title, BorderLayout.WEST);
        return band;
    }

    /** Flat tabs on the indigo band: the selected tab is mist with a pink underline. */
    static void styleTabs(JTabbedPane tabs) {
        tabs.setUI(new FlatTabsUI());
        tabs.setBackground(MIST);
        tabs.setOpaque(true);
    }

    /** A flat, rounded button in the color for its kind. */
    static JButton button(String text, Kind kind) {
        return new ThemedButton(text, kind.color);
    }

    private static Color mix(Color a, Color b, double t) {
        return new Color(
            (int) Math.round(a.getRed() * (1 - t) + b.getRed() * t),
            (int) Math.round(a.getGreen() * (1 - t) + b.getGreen() * t),
            (int) Math.round(a.getBlue() * (1 - t) + b.getBlue() * t));
    }

    /** Paints its own background and label, so it looks the same on macOS and Windows. */
    private static final class ThemedButton extends JButton {
        private final Color color;

        ThemedButton(String text, Color color) {
            super(text);
            this.color = color;
            setFont(getFont().deriveFont(Font.BOLD));
            setForeground(Color.WHITE);
            setContentAreaFilled(false);
            setBorderPainted(false);
            setFocusPainted(false);
            setOpaque(false);
            setRolloverEnabled(true);
            setCursor(Cursor.getPredefinedCursor(Cursor.HAND_CURSOR));
        }

        @Override
        public Dimension getPreferredSize() {
            FontMetrics fm = getFontMetrics(getFont());
            return new Dimension(fm.stringWidth(getText()) + 28, fm.getHeight() + 12);
        }

        @Override
        protected void paintComponent(Graphics g) {
            Graphics2D g2 = (Graphics2D) g.create();
            g2.setRenderingHint(RenderingHints.KEY_ANTIALIASING, RenderingHints.VALUE_ANTIALIAS_ON);
            g2.setRenderingHint(RenderingHints.KEY_TEXT_ANTIALIASING, RenderingHints.VALUE_TEXT_ANTIALIAS_ON);
            Color fill = color;
            Color text = Color.WHITE;
            if (!isEnabled()) {
                fill = mix(color, MIST, 0.6);   // faded: not available right now
                text = mix(Color.WHITE, MIST, 0.2);
            } else if (getModel().isPressed()) {
                fill = mix(color, Color.BLACK, 0.2);
            } else if (getModel().isRollover()) {
                fill = mix(color, Color.WHITE, 0.12);
            }
            g2.setColor(fill);
            g2.fillRoundRect(0, 0, getWidth(), getHeight(), 10, 10);
            g2.setColor(text);
            g2.setFont(getFont());
            FontMetrics fm = g2.getFontMetrics();
            int x = (getWidth() - fm.stringWidth(getText())) / 2;
            int y = (getHeight() + fm.getAscent() - fm.getDescent()) / 2;
            g2.drawString(getText(), x, y);
            g2.dispose();
        }
    }

    /** Tabs drawn flat on the indigo band, with no borders. */
    private static final class FlatTabsUI extends BasicTabbedPaneUI {
        @Override
        protected void installDefaults() {
            super.installDefaults();
            tabInsets = new Insets(8, 18, 8, 18);
            selectedTabPadInsets = new Insets(0, 0, 0, 0);
            tabAreaInsets = new Insets(4, 12, 0, 12);
            contentBorderInsets = new Insets(8, 10, 10, 10); // a mist margin around each page
        }

        @Override
        public void paint(Graphics g, JComponent c) {
            g.setColor(INDIGO);
            g.fillRect(0, 0, c.getWidth(), calculateTabAreaHeight(tabPane.getTabPlacement(), runCount, maxTabHeight));
            super.paint(g, c);
        }

        @Override
        protected void paintTabBackground(Graphics g, int placement, int index, int x, int y, int w, int h,
                                          boolean selected) {
            if (selected) {
                g.setColor(MIST);
                g.fillRect(x, y, w, h);
                g.setColor(PINK);
                g.fillRect(x, y + h - 3, w, 3);
            }
        }

        @Override
        protected void paintText(Graphics g, int placement, Font font, FontMetrics metrics, int index,
                                 String title, Rectangle textRect, boolean selected) {
            Graphics2D g2 = (Graphics2D) g;
            g2.setRenderingHint(RenderingHints.KEY_TEXT_ANTIALIASING, RenderingHints.VALUE_TEXT_ANTIALIAS_ON);
            g2.setFont(font.deriveFont(Font.BOLD));
            g2.setColor(selected ? INDIGO : MIST);
            g2.drawString(title, textRect.x, textRect.y + metrics.getAscent());
        }

        @Override
        protected int calculateTabWidth(int placement, int index, FontMetrics metrics) {
            // Room for the bold label.
            return super.calculateTabWidth(placement, index, metrics) + 8;
        }

        @Override
        protected void paintTabBorder(Graphics g, int placement, int index, int x, int y, int w, int h,
                                      boolean selected) {
            // no borders
        }

        @Override
        protected void paintFocusIndicator(Graphics g, int placement, Rectangle[] rects, int index,
                                           Rectangle iconRect, Rectangle textRect, boolean selected) {
            // no focus ring
        }

        @Override
        protected void paintContentBorder(Graphics g, int placement, int selectedIndex) {
            // no border around the page
        }
    }
}
