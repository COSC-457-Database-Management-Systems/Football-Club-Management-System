package fcms.ui;

import fcms.model.Player;

import java.awt.BorderLayout;
import java.awt.Color;
import java.awt.Component;
import java.awt.Dimension;
import java.awt.Graphics;
import java.awt.Graphics2D;
import java.awt.RenderingHints;
import java.text.Normalizer;
import java.util.ArrayList;
import java.util.Comparator;
import java.util.List;
import java.util.Locale;
import javax.swing.DefaultListCellRenderer;
import javax.swing.JComboBox;
import javax.swing.JLabel;
import javax.swing.JList;
import javax.swing.JPanel;
import javax.swing.JTextField;
import javax.swing.event.DocumentEvent;
import javax.swing.event.DocumentListener;

/**
 * Lets a scout find a player among many: a search box above a drop-down.
 * Typing part of a name or club narrows the drop-down as you type; accents and
 * capital letters are ignored, so "cubarsi" finds "Pau Cubarsí".
 */
class PlayerPicker extends JPanel {

    private static final String HINT = "Search by name or club…";

    private final JTextField search = new JTextField() {
        @Override
        protected void paintComponent(Graphics g) {
            super.paintComponent(g);
            if (getText().isEmpty() && isEnabled()) {
                Graphics2D g2 = (Graphics2D) g.create();
                g2.setRenderingHint(RenderingHints.KEY_TEXT_ANTIALIASING, RenderingHints.VALUE_TEXT_ANTIALIAS_ON);
                g2.setColor(new Color(140, 145, 142));
                g2.setFont(getFont());
                int y = (getHeight() + g2.getFontMetrics().getAscent() - g2.getFontMetrics().getDescent()) / 2;
                g2.drawString(HINT, getInsets().left + 2, y);
                g2.dispose();
            }
        }
    };
    private final JComboBox<Player> combo = new JComboBox<>();
    private final JLabel matches = new JLabel(" ");
    private List<Player> allPlayers = new ArrayList<>();

    PlayerPicker() {
        super(new BorderLayout(0, 4));
        search.setToolTipText("Type part of a player's name or club, e.g. \"yamal\" or \"barcelona\"");
        matches.setForeground(TableStyle.MUTED);
        matches.setFont(matches.getFont().deriveFont(11f));

        combo.setMaximumRowCount(15);
        combo.setPreferredSize(new Dimension(240, combo.getPreferredSize().height));
        combo.setRenderer(new DefaultListCellRenderer() {
            @Override
            public Component getListCellRendererComponent(JList<?> list, Object value, int index,
                                                          boolean selected, boolean focused) {
                super.getListCellRendererComponent(list, value, index, selected, focused);
                if (value instanceof Player p && p.clubName() != null) {
                    setText(p + "  ·  " + p.clubName());
                }
                return this;
            }
        });

        search.getDocument().addDocumentListener(new DocumentListener() {
            @Override public void insertUpdate(DocumentEvent e) { applySearch(); }
            @Override public void removeUpdate(DocumentEvent e) { applySearch(); }
            @Override public void changedUpdate(DocumentEvent e) { applySearch(); }
        });
        // Enter in the search box opens the list of matches.
        search.addActionListener(e -> {
            if (combo.getItemCount() > 0) {
                combo.requestFocusInWindow();
                combo.showPopup();
            }
        });

        add(search, BorderLayout.NORTH);
        add(combo, BorderLayout.CENTER);
        add(matches, BorderLayout.SOUTH);
    }

    /** Loads the players to choose from, sorted by name, and clears the search. */
    void setPlayers(List<Player> players) {
        allPlayers = new ArrayList<>(players);
        allPlayers.sort(Comparator.comparing(Player::toString, String.CASE_INSENSITIVE_ORDER));
        search.setText("");
        applySearch();
    }

    /** The chosen player, or null if the search matched nobody. */
    Player getSelectedPlayer() {
        return (Player) combo.getSelectedItem();
    }

    /** Selects a player by id, clearing the search first so the player is in the list. */
    void selectPlayer(int playerId) {
        search.setText("");
        SwingApp.selectById(combo, playerId, Player::playerId);
    }

    /** Clears the search and selects the first player. */
    void reset() {
        search.setText("");
        if (combo.getItemCount() > 0) {
            combo.setSelectedIndex(0);
        }
    }

    @Override
    public void setEnabled(boolean enabled) {
        super.setEnabled(enabled);
        search.setEnabled(enabled);
        combo.setEnabled(enabled);
        search.setVisible(enabled);  // nothing to search while the player is locked
        matches.setVisible(enabled);
    }

    private void applySearch() {
        String query = normalize(search.getText().trim());
        Player previous = getSelectedPlayer();
        combo.removeAllItems();
        for (Player p : allPlayers) {
            String haystack = normalize(p + " " + (p.clubName() == null ? "" : p.clubName()));
            if (query.isEmpty() || haystack.contains(query)) {
                combo.addItem(p);
            }
        }
        if (previous != null) {
            SwingApp.selectById(combo, previous.playerId(), Player::playerId);
        }
        int n = combo.getItemCount();
        matches.setText(query.isEmpty() ? n + " players"
            : n == 0 ? "No player matches \"" + search.getText().trim() + "\""
            : n + (n == 1 ? " match" : " matches"));
    }

    /** Lower case without accents, so "Cubarsí" and "cubarsi" compare equal. */
    private static String normalize(String s) {
        return Normalizer.normalize(s, Normalizer.Form.NFD).replaceAll("\\p{M}", "").toLowerCase(Locale.ROOT);
    }
}
