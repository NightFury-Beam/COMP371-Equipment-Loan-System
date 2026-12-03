package comp371.equipment.domain;
public final class Checks {
    private Checks() {}
    public static String text(String value, String label) {
        if (value == null || value.isBlank()) throw new RuleViolation(label + " is required.");
        if (value.trim().length() > 120) throw new RuleViolation(label + " must be 120 characters or fewer.");
        return value.trim();
    }
}
