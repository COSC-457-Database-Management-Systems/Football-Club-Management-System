package fcms.model;

/**
 * The filters a scout chooses on the Player Search screen.
 * A null (or blank) filter means "any"; the minimums use 0 for "any".
 */
public record PlayerSearchCriteria(String name, String position, Integer maxAge, String nationality,
                                   String country, Integer clubId,
                                   int minMinutes, int minGoals, int minAssists) {}
