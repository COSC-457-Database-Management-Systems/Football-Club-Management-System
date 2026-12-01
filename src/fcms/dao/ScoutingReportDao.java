package fcms.dao;

import fcms.db.Database;
import fcms.model.PlayerRanking;
import fcms.model.ScoutingReport;

import java.sql.Connection;
import java.sql.Date;
import java.sql.PreparedStatement;
import java.sql.ResultSet;
import java.sql.SQLException;
import java.util.ArrayList;
import java.util.List;

/** Data access for the scouting_report table. */
public class ScoutingReportDao {

    public List<ScoutingReport> findAll() throws SQLException {
        String sql = "SELECT r.report_id, r.player_id, r.scout_id, r.match_date, r.rating, r.status, "
                   + "       r.positive_notes, r.negative_notes, "
                   + "       CONCAT_WS(' ', p.first_name, p.last_name) AS player_name, "
                   + "       CONCAT(s.first_name, ' ', s.last_name) AS scout_name "
                   + "FROM scouting_report r "
                   + "JOIN player p ON p.player_id = r.player_id "
                   + "JOIN scout s  ON s.scout_id  = r.scout_id "
                   + "ORDER BY r.match_date DESC";
        List<ScoutingReport> reports = new ArrayList<>();
        try (Connection conn = Database.getConnection();
             PreparedStatement ps = conn.prepareStatement(sql);
             ResultSet rs = ps.executeQuery()) {
            while (rs.next()) {
                reports.add(new ScoutingReport(
                    rs.getInt("report_id"),
                    rs.getInt("player_id"),
                    rs.getInt("scout_id"),
                    rs.getDate("match_date").toLocalDate(),
                    rs.getInt("rating"),
                    rs.getString("status"),
                    rs.getString("positive_notes"),
                    rs.getString("negative_notes"),
                    rs.getString("player_name"),
                    rs.getString("scout_name")));
            }
        }
        return reports;
    }

    public void insert(ScoutingReport r) throws SQLException {
        String sql = "INSERT INTO scouting_report "
                   + "(player_id, scout_id, match_date, rating, status, positive_notes, negative_notes) "
                   + "VALUES (?, ?, ?, ?, ?, ?, ?)";
        try (Connection conn = Database.getConnection();
             PreparedStatement ps = conn.prepareStatement(sql)) {
            fill(ps, r);
            ps.executeUpdate();
        }
    }

    public void update(ScoutingReport r) throws SQLException {
        String sql = "UPDATE scouting_report SET player_id = ?, scout_id = ?, match_date = ?, rating = ?, "
                   + "status = ?, positive_notes = ?, negative_notes = ? WHERE report_id = ?";
        try (Connection conn = Database.getConnection();
             PreparedStatement ps = conn.prepareStatement(sql)) {
            fill(ps, r);
            ps.setInt(8, r.reportId());
            ps.executeUpdate();
        }
    }

    public void delete(int reportId) throws SQLException {
        String sql = "DELETE FROM scouting_report WHERE report_id = ?";
        try (Connection conn = Database.getConnection();
             PreparedStatement ps = conn.prepareStatement(sql)) {
            ps.setInt(1, reportId);
            ps.executeUpdate();
        }
    }

    /** JOIN + GROUP BY + HAVING: players with at least minReports reports, best average first. */
    public List<PlayerRanking> rankPlayers(int minReports) throws SQLException {
        String sql = "SELECT p.player_id, CONCAT_WS(' ', p.first_name, p.last_name) AS player_name, "
                   + "       p.position, COALESCE(c.name, 'Free agent') AS club_name, "
                   + "       COUNT(*) AS report_count, AVG(r.rating) AS avg_rating, MAX(r.rating) AS best_rating "
                   + "FROM player p "
                   + "JOIN scouting_report r ON r.player_id = p.player_id "
                   + "LEFT JOIN club c ON c.club_id = p.club_id "
                   + "GROUP BY p.player_id, p.first_name, p.last_name, p.position, c.name "
                   + "HAVING COUNT(*) >= ? "
                   + "ORDER BY avg_rating DESC, report_count DESC";
        List<PlayerRanking> rows = new ArrayList<>();
        try (Connection conn = Database.getConnection();
             PreparedStatement ps = conn.prepareStatement(sql)) {
            ps.setInt(1, minReports);
            try (ResultSet rs = ps.executeQuery()) {
                while (rs.next()) {
                    rows.add(new PlayerRanking(
                        rs.getInt("player_id"),
                        rs.getString("player_name"),
                        rs.getString("position"),
                        rs.getString("club_name"),
                        rs.getInt("report_count"),
                        rs.getDouble("avg_rating"),
                        rs.getInt("best_rating")));
                }
            }
        }
        return rows;
    }

    /** Sets parameters 1-7, shared by insert and update. */
    private void fill(PreparedStatement ps, ScoutingReport r) throws SQLException {
        ps.setInt(1, r.playerId());
        ps.setInt(2, r.scoutId());
        ps.setDate(3, Date.valueOf(r.matchDate()));
        ps.setInt(4, r.rating());
        ps.setString(5, r.status());
        ps.setString(6, r.positiveNotes());
        ps.setString(7, r.negativeNotes());
    }
}
