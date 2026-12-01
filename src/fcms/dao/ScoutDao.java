package fcms.dao;

import fcms.db.Database;
import fcms.model.Scout;

import java.sql.Connection;
import java.sql.PreparedStatement;
import java.sql.ResultSet;
import java.sql.SQLException;
import java.util.ArrayList;
import java.util.List;

/** Data access for the scout table (read-only lookup in the app). */
public class ScoutDao {

    public List<Scout> findAll() throws SQLException {
        String sql = "SELECT scout_id, first_name, last_name, email, phone_number, hire_date "
                   + "FROM scout ORDER BY last_name, first_name";
        List<Scout> scouts = new ArrayList<>();
        try (Connection conn = Database.getConnection();
             PreparedStatement ps = conn.prepareStatement(sql);
             ResultSet rs = ps.executeQuery()) {
            while (rs.next()) {
                scouts.add(new Scout(
                    rs.getInt("scout_id"),
                    rs.getString("first_name"),
                    rs.getString("last_name"),
                    rs.getString("email"),
                    rs.getString("phone_number"),
                    rs.getDate("hire_date").toLocalDate()));
            }
        }
        return scouts;
    }
}
