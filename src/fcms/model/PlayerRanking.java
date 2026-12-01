package fcms.model;

/** One row of the player ranking query (JOIN + GROUP BY). Not a table. */
public record PlayerRanking(int playerId, String playerName, String position, String clubName,
                            int reportCount, double avgRating, int bestRating) {}
