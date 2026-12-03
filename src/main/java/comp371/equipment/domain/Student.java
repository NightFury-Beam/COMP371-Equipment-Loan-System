package comp371.equipment.domain;
public record Student(String id, String name, boolean active) {
    public Student { id = Checks.text(id, "Student ID"); name = Checks.text(name, "Student name"); }
}
