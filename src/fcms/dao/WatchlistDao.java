package fcms.dao;

import fcms.db.Database;
import fcms.model.WatchlistEntry;

import java.sql.Connection;
import java.sql.PreparedStatement;
import java.sql.ResultSet;
import java.sql.SQLException;
import java.util.ArrayList;
import java.util.List;

/** Data access for the watchlist table. The key is (scout_id, player_id). */
public class WatchlistDao {

    public List<WatchlistEntry> findAll() throws SQLException {
        // EXISTS checks whether this scout has filed any report on this player yet.
        String sql = "SELECT w.scout_id, w.player_id, w.date_added, w.priority, "
                   + "       CONCAT(s.first_name, ' ', s.last_name) AS scout_name, "
                   + "       CONCAT_WS(' ', p.first_name, p.last_name) AS player_name, "
                   + "       p.position, c.name AS club_name, "
                   + "       EXISTS (SELECT 1 FROM scouting_report r "
                   + "               WHERE r.scout_id = w.scout_id AND r.player_id = w.player_id) AS reported "
                   + "FROM watchlist w "
                   + "JOIN scout s  ON s.scout_id  = w.scout_id "
                   + "JOIN player p ON p.player_id = w.player_id "
                   + "LEFT JOIN club c ON c.club_id = p.club_id "
                   + "ORDER BY scout_name, FIELD(w.priority, 'High', 'Medium', 'Low'), w.date_added";
        List<WatchlistEntry> entries = new ArrayList<>();
        try (Connection conn = Database.getConnection();
             PreparedStatement ps = conn.prepareStatement(sql);
             ResultSet rs = ps.executeQuery()) {
            while (rs.next()) {
                entries.add(new WatchlistEntry(
                    rs.getInt("scout_id"),
                    rs.getInt("player_id"),
                    rs.getDate("date_added").toLocalDate(),
                    rs.getString("priority"),
                    rs.getString("scout_name"),
                    rs.getString("player_name"),
                    rs.getString("position"),
                    rs.getString("club_name"),
                    rs.getBoolean("reported")));
            }
        }
        return entries;
    }

    /** date_added is left to the column default (today). */
    public void insert(int scoutId, int playerId, String priority) throws SQLException {
        String sql = "INSERT INTO watchlist (scout_id, player_id, priority) VALUES (?, ?, ?)";
        try (Connection conn = Database.getConnection();
             PreparedStatement ps = conn.prepareStatement(sql)) {
            ps.setInt(1, scoutId);
            ps.setInt(2, playerId);
            ps.setString(3, priority);
            ps.executeUpdate();
        }
    }

    public void updatePriority(int scoutId, int playerId, String priority) throws SQLException {
        String sql = "UPDATE watchlist SET priority = ? WHERE scout_id = ? AND player_id = ?";
        try (Connection conn = Database.getConnection();
             PreparedStatement ps = conn.prepareStatement(sql)) {
            ps.setString(1, priority);
            ps.setInt(2, scoutId);
            ps.setInt(3, playerId);
            ps.executeUpdate();
        }
    }

    public void delete(int scoutId, int playerId) throws SQLException {
        String sql = "DELETE FROM watchlist WHERE scout_id = ? AND player_id = ?";
        try (Connection conn = Database.getConnection();
             PreparedStatement ps = conn.prepareStatement(sql)) {
            ps.setInt(1, scoutId);
            ps.setInt(2, playerId);
            ps.executeUpdate();
        }
    }
}
