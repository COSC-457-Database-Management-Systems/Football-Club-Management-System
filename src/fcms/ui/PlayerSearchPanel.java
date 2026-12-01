package fcms.ui;

import fcms.dao.ClubDao;
import fcms.dao.PlayerSeasonStatsDao;
import fcms.dao.ScoutDao;
import fcms.dao.WatchlistDao;
import fcms.model.Club;
import fcms.model.Player;
import fcms.model.PlayerSearchCriteria;
import fcms.model.PlayerSearchResult;
import fcms.model.PlayerSeasonStats;
import fcms.model.Scout;

import java.awt.BorderLayout;
import java.awt.FlowLayout;
import java.awt.Font;
import java.awt.GridBagConstraints;
import java.awt.GridBagLayout;
import java.awt.Insets;
import java.time.Year;
import java.util.ArrayList;
import java.util.List;
import java.util.TreeSet;
import javax.swing.BorderFactory;
import javax.swing.JButton;
import javax.swing.JComboBox;
import javax.swing.JComponent;
import javax.swing.JLabel;
import javax.swing.JPanel;
import javax.swing.JScrollPane;
import javax.swing.JSpinner;
import javax.swing.JTable;
import javax.swing.JTextField;
import javax.swing.ListSelectionModel;
import javax.swing.SpinnerNumberModel;
import javax.swing.table.DefaultTableModel;

/**
 * Player Search: scouts filter real players by profile and season stats, then add a
 * promising player to a scout's watchlist. Players are read-only here; they come from
 * league data, not from the scouts.
 */
public class PlayerSearchPanel extends JPanel implements SwingApp.Refreshable {

    private static final String ANY = "Any";
    private static final Club ANY_CLUB = new Club(0, ANY, "");

    private final PlayerSeasonStatsDao statsDao = new PlayerSeasonStatsDao();
    private final ClubDao clubDao = new ClubDao();
    private final ScoutDao scoutDao = new ScoutDao();
    private final WatchlistDao watchlistDao = new WatchlistDao();

    private final DefaultTableModel tableModel = SwingApp.readOnlyModel(
        new String[] {"ID", "Player", "Age", "Pos", "Nation", "Club", "MP", "Min",
                      "Gls", "Ast", "G+A/90", "SoT", "Tkl", "Int", "CS"});
    private final JTable table = new JTable(tableModel);
    private List<PlayerSearchResult> results = new ArrayList<>();
    private final JLabel resultCount = new JLabel(" ");

    // Filters
    private final JTextField name = new JTextField(12);
    private final JComboBox<String> position = new JComboBox<>(new String[] {ANY, "GK", "DEF", "MID", "FWD"});
    private final JSpinner maxAge = new JSpinner(new SpinnerNumberModel(0, 0, 45, 1));
    private final JTextField nationality = new JTextField(4);
    private final JComboBox<String> league = new JComboBox<>();
    private final JComboBox<Club> club = new JComboBox<>();
    private final JSpinner minMinutes = new JSpinner(new SpinnerNumberModel(0, 0, 5000, 90));
    private final JSpinner minGoals = new JSpinner(new SpinnerNumberModel(0, 0, 100, 1));
    private final JSpinner minAssists = new JSpinner(new SpinnerNumberModel(0, 0, 100, 1));

    // Add to watchlist
    private final JComboBox<Scout> scout = new JComboBox<>();
    private final JComboBox<String> priority = new JComboBox<>(new String[] {"High", "Medium", "Low"});

    public PlayerSearchPanel() {
        super(new BorderLayout());

        JPanel filters = new JPanel(new GridBagLayout());
        filters.setBorder(BorderFactory.createEmptyBorder(0, 0, 8, 0));
        JLabel heading = new JLabel("Search players");
        heading.setFont(heading.getFont().deriveFont(Font.BOLD, 15f));
        GridBagConstraints h = new GridBagConstraints();
        h.gridx = 0;
        h.gridy = 0;
        h.gridwidth = 10;
        h.anchor = GridBagConstraints.WEST;
        h.insets = new Insets(0, 2, 6, 2);
        filters.add(heading, h);
        // Row 0: who the player is. Row 1: what they have done this season.
        addFilter(filters, 1, 0, "Name contains", name);
        addFilter(filters, 1, 1, "Position", position);
        addFilter(filters, 1, 2, "Nationality (e.g. ESP)", nationality);
        addFilter(filters, 1, 3, "League country", league);
        addFilter(filters, 1, 4, "Club", club);
        addFilter(filters, 2, 0, "Max age (0 = any)", maxAge);
        addFilter(filters, 2, 1, "Min minutes", minMinutes);
        addFilter(filters, 2, 2, "Min goals", minGoals);
        addFilter(filters, 2, 3, "Min assists", minAssists);

        JButton search = Theme.button("Search", Theme.Kind.PRIMARY);
        JButton reset = Theme.button("Reset filters", Theme.Kind.SECONDARY);
        search.addActionListener(e -> runSearch());
        reset.addActionListener(e -> resetFilters());
        name.addActionListener(e -> runSearch()); // Enter in the name box searches
        JPanel searchButtons = new JPanel(new FlowLayout(FlowLayout.LEFT, 6, 0));
        searchButtons.add(search);
        searchButtons.add(reset);
        searchButtons.add(resultCount);
        GridBagConstraints c = new GridBagConstraints();
        c.gridx = 0;
        c.gridy = 3;
        c.gridwidth = 10;
        c.anchor = GridBagConstraints.WEST;
        c.insets = new Insets(4, 2, 2, 2);
        filters.add(searchButtons, c);
        add(filters, BorderLayout.NORTH);

        table.setSelectionMode(ListSelectionModel.SINGLE_SELECTION);
        table.setAutoCreateRowSorter(true); // click a column header to sort
        TableStyle.apply(table, 0, 2, 3, 4, 6, 7, 8, 9, 10, 11, 12, 13, 14); // all but Player and Club
        TableStyle.widths(table, 40, 170, 45, 50, 60, 130, 45, 55, 45, 45, 65, 45, 45, 45, 45);
        table.setToolTipText("MP = matches played, Min = minutes, Gls = goals, Ast = assists, "
            + "G+A/90 = goals + assists per 90 minutes, SoT = shots on target, Tkl = tackles won, "
            + "Int = interceptions, CS = clean sheets (goalkeepers)");
        add(new JScrollPane(table), BorderLayout.CENTER);

        JButton addToWatchlist = Theme.button("Add selected player to watchlist", Theme.Kind.PRIMARY);
        addToWatchlist.addActionListener(e -> addToWatchlist());
        JPanel watch = new JPanel(new FlowLayout(FlowLayout.LEFT));
        watch.setBorder(BorderFactory.createEmptyBorder(6, 0, 0, 0));
        JLabel watchHeading = new JLabel("Watchlist");
        watchHeading.setFont(watchHeading.getFont().deriveFont(Font.BOLD));
        watchHeading.setBorder(BorderFactory.createEmptyBorder(0, 0, 0, 14)); // gap before "Scout"
        watch.add(watchHeading);
        watch.add(new JLabel("Scout"));
        watch.add(scout);
        watch.add(new JLabel("Priority"));
        watch.add(priority);
        watch.add(addToWatchlist);
        add(watch, BorderLayout.SOUTH);
    }

    /** Loads the drop-down lists once (clubs and scouts are not edited in the app), then searches. */
    @Override
    public void refresh() {
        try {
            if (club.getItemCount() == 0) {
                List<Club> clubs = clubDao.findAll();
                club.addItem(ANY_CLUB);
                TreeSet<String> countries = new TreeSet<>();
                for (Club cl : clubs) {
                    club.addItem(cl);
                    countries.add(cl.country());
                }
                league.addItem(ANY);
                for (String country : countries) {
                    league.addItem(country);
                }
                for (Scout s : scoutDao.findAll()) {
                    scout.addItem(s);
                }
            }
            runSearch();
        } catch (Exception ex) {
            SwingApp.showError(this, ex);
        }
    }

    private void runSearch() {
        try {
            String chosenPosition = (String) position.getSelectedItem();
            String chosenLeague = (String) league.getSelectedItem();
            Club chosenClub = (Club) club.getSelectedItem();
            int age = (Integer) maxAge.getValue();
            PlayerSearchCriteria criteria = new PlayerSearchCriteria(
                name.getText(),
                ANY.equals(chosenPosition) ? null : chosenPosition,
                age == 0 ? null : age,
                nationality.getText(),
                ANY.equals(chosenLeague) ? null : chosenLeague,
                chosenClub == null || chosenClub == ANY_CLUB ? null : chosenClub.clubId(),
                (Integer) minMinutes.getValue(),
                (Integer) minGoals.getValue(),
                (Integer) minAssists.getValue());

            results = statsDao.search(criteria);
            int thisYear = Year.now().getValue();
            tableModel.setRowCount(0);
            for (PlayerSearchResult r : results) {
                Player p = r.player();
                PlayerSeasonStats s = r.stats();
                tableModel.addRow(new Object[] {
                    p.playerId(), p.toString(), thisYear - p.birthYear(), p.position(), p.nationality(),
                    p.clubName(), s.matchesPlayed(), s.minutes(), s.goals(), s.assists(),
                    r.goalContributionsPer90(), s.shotsOnTarget(), s.tacklesWon(), s.interceptions(),
                    s.cleanSheets()});
            }
            resultCount.setText(results.size() + (results.size() == 1 ? " player found" : " players found"));
        } catch (Exception ex) {
            SwingApp.showError(this, ex);
        }
    }

    private void resetFilters() {
        name.setText("");
        position.setSelectedIndex(0);
        maxAge.setValue(0);
        nationality.setText("");
        league.setSelectedIndex(0);
        club.setSelectedIndex(0);
        minMinutes.setValue(0);
        minGoals.setValue(0);
        minAssists.setValue(0);
        runSearch();
    }

    private void addToWatchlist() {
        try {
            int row = SwingApp.selectedModelRow(table);
            if (row < 0) {
                throw new IllegalArgumentException("Select a player in the results first.");
            }
            Scout s = (Scout) scout.getSelectedItem();
            if (s == null) {
                throw new IllegalArgumentException("Choose a scout.");
            }
            Player p = results.get(row).player();
            watchlistDao.insert(s.scoutId(), p.playerId(), (String) priority.getSelectedItem());
            SwingApp.showInfo(this, p + " added to " + s + "'s watchlist.");
        } catch (Exception ex) {
            SwingApp.showError(this, ex);
        }
    }

    /** Places "label field" at a row and pair position in the filter grid. */
    private static void addFilter(JPanel panel, int row, int pair, String label, JComponent field) {
        GridBagConstraints c = new GridBagConstraints();
        c.gridy = row;
        c.insets = new Insets(2, 6, 2, 2);
        c.anchor = GridBagConstraints.WEST; // labels line up on the left
        c.gridx = pair * 2;
        panel.add(new JLabel(label), c);
        c.gridx = pair * 2 + 1;
        c.anchor = GridBagConstraints.WEST;
        c.fill = GridBagConstraints.HORIZONTAL;
        c.weightx = 1;
        panel.add(field, c);
    }
}
