package fcms.ui;

import fcms.dao.ScoutingReportDao;
import fcms.model.PlayerRanking;

import java.awt.BorderLayout;
import java.awt.FlowLayout;
import javax.swing.JButton;
import javax.swing.JLabel;
import javax.swing.JPanel;
import javax.swing.JScrollPane;
import javax.swing.JSpinner;
import javax.swing.JTable;
import javax.swing.SpinnerNumberModel;
import javax.swing.table.DefaultTableModel;

/** Read-only screen: JOIN + GROUP BY + HAVING ranking of players by average report rating. */
public class RankingsPanel extends JPanel implements SwingApp.Refreshable {

    private final ScoutingReportDao reportDao = new ScoutingReportDao();

    private final DefaultTableModel tableModel = SwingApp.readOnlyModel(
        new String[] {"Rank", "Player", "Position", "Club", "Reports", "Avg rating", "Best rating"});
    private final JSpinner minReports = new JSpinner(new SpinnerNumberModel(1, 1, 20, 1));

    public RankingsPanel() {
        super(new BorderLayout());

        JButton run = Theme.button("Show rankings", Theme.Kind.PRIMARY);
        run.addActionListener(e -> refresh());

        JPanel top = new JPanel(new FlowLayout(FlowLayout.LEFT));
        top.add(new JLabel("Minimum number of reports:"));
        top.add(minReports);
        top.add(run);
        add(top, BorderLayout.NORTH);
        JTable table = new JTable(tableModel);
        table.setAutoCreateRowSorter(true); // click a column header to sort
        TableStyle.apply(table, 0, 2, 4, 5, 6); // centered: Rank, Position, Reports, Avg, Best
        TableStyle.widths(table, 55, 200, 80, 170, 75, 90, 90);
        add(new JScrollPane(table), BorderLayout.CENTER);
    }

    @Override
    public void refresh() {
        try {
            tableModel.setRowCount(0);
            int rank = 1;
            for (PlayerRanking r : reportDao.rankPlayers((Integer) minReports.getValue())) {
                tableModel.addRow(new Object[] {
                    rank++, r.playerName(), r.position(), r.clubName(), r.reportCount(),
                    Math.round(r.avgRating() * 100) / 100.0, r.bestRating()});
            }
        } catch (Exception ex) {
            SwingApp.showError(this, ex);
        }
    }
}
