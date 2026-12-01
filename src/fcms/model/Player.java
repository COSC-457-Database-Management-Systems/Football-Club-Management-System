package fcms.model;

/**
 * One row of the player table. firstName is null for single-name players,
 * clubId is null for a free agent, and clubName is filled by joins.
 */
public record Player(Integer playerId, String firstName, String lastName, int birthYear,
                     String position, String nationality, Integer clubId, String clubName) {
    @Override
    public String toString() {
        return firstName == null ? lastName : firstName + " " + lastName;
    }
}
