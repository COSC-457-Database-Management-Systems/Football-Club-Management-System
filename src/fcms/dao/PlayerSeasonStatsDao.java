package fcms.dao;

import fcms.db.Database;
import fcms.model.Player;
import fcms.model.PlayerSearchCriteria;
import fcms.model.PlayerSearchResult;
import fcms.model.PlayerSeasonStats;

import java.sql.Connection;
import java.sql.PreparedStatement;
import java.sql.ResultSet;
import java.sql.SQLException;
import java.util.ArrayList;
import java.util.List;

/** Data access for the player_season_stats table, including the scout's player search. */
public class PlayerSeasonStatsDao {

    public static final String CURRENT_SEASON = "2026-2027";

    /**
     * Finds players in the current season that match every filter the scout filled in.
     * Only the chosen filters are added to the WHERE clause; each one uses a ? placeholder,
     * so user input is never pasted into the SQL text.
     */
    public List<PlayerSearchResult> search(PlayerSearchCriteria c) throws SQLException {
        StringBuilder sql = new StringBuilder(
              "SELECT p.player_id, p.first_name, p.last_name, p.birth_year, p.position, p.nationality, "
            + "       p.club_id, c.name AS club_name, "
            + "       s.season, s.matches_played, s.starts, s.minutes, s.goals, s.assists, "
            + "       s.shots_on_target, s.tackles_won, s.interceptions, s.yellow_cards, s.red_cards, "
            + "       s.clean_sheets, "
            + "       (s.goals + s.assists) * 90 / NULLIF(s.minutes, 0) AS ga_per_90 "
            + "FROM player p "
            + "JOIN player_season_stats s ON s.player_id = p.player_id "
            + "LEFT JOIN club c ON c.club_id = p.club_id "
            + "WHERE s.season = ? AND s.minutes >= ? AND s.goals >= ? AND s.assists >= ?");
        List<Object> params = new ArrayList<>(List.of(CURRENT_SEASON, c.minMinutes(), c.minGoals(), c.minAssists()));

        if (c.name() != null && !c.name().isBlank()) {
            sql.append(" AND CONCAT_WS(' ', p.first_name, p.last_name) LIKE ?");
            params.add("%" + c.name().trim() + "%");
        }
        if (c.position() != null) {
            sql.append(" AND p.position = ?");
            params.add(c.position());
        }
        if (c.maxAge() != null) {
            sql.append(" AND YEAR(CURDATE()) - p.birth_year <= ?");
            params.add(c.maxAge());
        }
        if (c.nationality() != null && !c.nationality().isBlank()) {
            sql.append(" AND p.nationality = ?");
            params.add(c.nationality().trim().toUpperCase());
        }
        if (c.country() != null) {
            sql.append(" AND c.country = ?");
            params.add(c.country());
        }
        if (c.clubId() != null) {
            sql.append(" AND p.club_id = ?");
            params.add(c.clubId());
        }
        sql.append(" ORDER BY ga_per_90 DESC, s.minutes DESC");

        List<PlayerSearchResult> results = new ArrayList<>();
        try (Connection conn = Database.getConnection();
             PreparedStatement ps = conn.prepareStatement(sql.toString())) {
            for (int i = 0; i < params.size(); i++) {
                ps.setObject(i + 1, params.get(i));
            }
            try (ResultSet rs = ps.executeQuery()) {
                while (rs.next()) {
                    Player player = new Player(
                        rs.getInt("player_id"),
                        rs.getString("first_name"),
                        rs.getString("last_name"),
                        rs.getInt("birth_year"),
                        rs.getString("position"),
                        rs.getString("nationality"),
                        (Integer) rs.getObject("club_id"),
                        rs.getString("club_name"));
                    PlayerSeasonStats stats = new PlayerSeasonStats(
                        rs.getInt("player_id"),
                        rs.getString("season"),
                        rs.getInt("matches_played"),
                        rs.getInt("starts"),
                        rs.getInt("minutes"),
                        rs.getInt("goals"),
                        rs.getInt("assists"),
                        rs.getInt("shots_on_target"),
                        rs.getInt("tackles_won"),
                        rs.getInt("interceptions"),
                        rs.getInt("yellow_cards"),
                        rs.getInt("red_cards"),
                        (Integer) rs.getObject("clean_sheets"));
                    Object per90 = rs.getObject("ga_per_90");
                    results.add(new PlayerSearchResult(
                        player, stats, per90 == null ? null : ((Number) per90).doubleValue()));
                }
            }
        }
        return results;
    }
}
