package fcms.model;

/**
 * One row of the player search (player JOIN club JOIN player_season_stats). Not a table.
 * goalContributionsPer90 is derived: (goals + assists) per 90 minutes, null if no minutes.
 */
public record PlayerSearchResult(Player player, PlayerSeasonStats stats, Double goalContributionsPer90) {}
