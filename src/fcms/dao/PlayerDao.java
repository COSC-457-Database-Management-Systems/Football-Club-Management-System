package fcms.dao;

import fcms.db.Database;
import fcms.model.Player;

import java.sql.Connection;
import java.sql.PreparedStatement;
import java.sql.ResultSet;
import java.sql.SQLException;
import java.util.ArrayList;
import java.util.List;

/**
 * Data access for the player table. Players come from real league data, so the app only
 * reads them (scouts find existing players; they do not create them).
 */
public class PlayerDao {

    public List<Player> findAll() throws SQLException {
        String sql = "SELECT p.player_id, p.first_name, p.last_name, p.birth_year, p.position, "
                   + "       p.nationality, p.club_id, c.name AS club_name "
                   + "FROM player p LEFT JOIN club c ON c.club_id = p.club_id "
                   + "ORDER BY p.last_name, p.first_name";
        List<Player> players = new ArrayList<>();
        try (Connection conn = Database.getConnection();
             PreparedStatement ps = conn.prepareStatement(sql);
             ResultSet rs = ps.executeQuery()) {
            while (rs.next()) {
                players.add(new Player(
                    rs.getInt("player_id"),
                    rs.getString("first_name"),
                    rs.getString("last_name"),
                    rs.getInt("birth_year"),
                    rs.getString("position"),
                    rs.getString("nationality"),
                    (Integer) rs.getObject("club_id"),
                    rs.getString("club_name")));
            }
        }
        return players;
    }
}
