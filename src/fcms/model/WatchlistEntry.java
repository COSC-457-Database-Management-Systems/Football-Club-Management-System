package fcms.model;

import java.time.LocalDate;

/**
 * One row of the watchlist table. The other fields are filled by the list query:
 * names, the player's position and club, and whether this scout has reported on
 * this player yet (reported).
 */
public record WatchlistEntry(int scoutId, int playerId, LocalDate dateAdded, String priority,
                             String scoutName, String playerName, String position, String clubName,
                             boolean reported) {}
