package fcms.model;

import java.time.LocalDate;

/** One row of the scout table. */
public record Scout(int scoutId, String firstName, String lastName, String email,
                    String phoneNumber, LocalDate hireDate) {
    @Override
    public String toString() {
        return firstName + " " + lastName;
    }
}
