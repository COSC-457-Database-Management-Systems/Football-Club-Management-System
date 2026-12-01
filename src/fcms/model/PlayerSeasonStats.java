package fcms.model;

/** One row of the player_season_stats table. cleanSheets is null for outfield players. */
public record PlayerSeasonStats(int playerId, String season, int matchesPlayed, int starts, int minutes,
                                int goals, int assists, int shotsOnTarget, int tacklesWon,
                                int interceptions, int yellowCards, int redCards, Integer cleanSheets) {}
