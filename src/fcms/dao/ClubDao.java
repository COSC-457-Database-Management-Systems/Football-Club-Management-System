package fcms.dao;

import fcms.db.Database;
import fcms.model.Club;

import java.sql.Connection;
import java.sql.PreparedStatement;
import java.sql.ResultSet;
import java.sql.SQLException;
import java.util.ArrayList;
import java.util.List;

/** Data access for the club table (read-only lookup in the app). */
public class ClubDao {

    public List<Club> findAll() throws SQLException {
        String sql = "SELECT club_id, name, country FROM club ORDER BY name";
        List<Club> clubs = new ArrayList<>();
        try (Connection conn = Database.getConnection();
             PreparedStatement ps = conn.prepareStatement(sql);
             ResultSet rs = ps.executeQuery()) {
            while (rs.next()) {
                clubs.add(new Club(rs.getInt("club_id"), rs.getString("name"), rs.getString("country")));
            }
        }
        return clubs;
    }
}
