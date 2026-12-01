package fcms.model;

import java.time.LocalDate;

/** One row of the scouting_report table. playerName and scoutName are filled by joins. */
public record ScoutingReport(Integer reportId, int playerId, int scoutId, LocalDate matchDate,
                             int rating, String status, String positiveNotes, String negativeNotes,
                             String playerName, String scoutName) {}
