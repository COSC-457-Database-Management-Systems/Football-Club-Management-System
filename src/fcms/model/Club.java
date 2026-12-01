package fcms.model;

/** One row of the club table. */
public record Club(int clubId, String name, String country) {
    @Override
    public String toString() {
        return name;
    }
}
