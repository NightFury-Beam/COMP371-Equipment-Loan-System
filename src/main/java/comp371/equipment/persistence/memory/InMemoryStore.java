package comp371.equipment.persistence.memory;
import comp371.equipment.domain.*;
import comp371.equipment.repository.*;
import java.util.*;
import java.util.function.Supplier;
public final class InMemoryStore implements RepositoryStore {
    private Map<String, Student> studentData = new LinkedHashMap<>();
    private Map<String, EquipmentItem> equipmentData = new LinkedHashMap<>();
    private Map<String, Loan> loanData = new LinkedHashMap<>();
    private final StudentRepository students = new StudentRepository() {
        public Optional<Student> findById(String id) { return Optional.ofNullable(studentData.get(id)); }
        public List<Student> findAll() { return List.copyOf(studentData.values()); }
        public void save(Student value) { studentData.put(value.id(), value); }
    };
    private final EquipmentRepository equipment = new EquipmentRepository() {
        public Optional<EquipmentItem> findById(String id) { return Optional.ofNullable(equipmentData.get(id)); }
        public List<EquipmentItem> findAll() { return List.copyOf(equipmentData.values()); }
        public void save(EquipmentItem value) { equipmentData.put(value.id(), value); }
    };
    private final LoanRepository loans = new LoanRepository() {
        public Optional<Loan> findById(String id) { return Optional.ofNullable(loanData.get(id)); }
        public List<Loan> findAll() { return List.copyOf(loanData.values()); }
        public void save(Loan value) { loanData.put(value.id(), value); }
    };
    public StudentRepository students() { return students; }
    public EquipmentRepository equipment() { return equipment; }
    public LoanRepository loans() { return loans; }
    public synchronized <T> T transaction(Supplier<T> work) {
        var oldStudents = new LinkedHashMap<>(studentData);
        var oldEquipment = new LinkedHashMap<>(equipmentData);
        var oldLoans = new LinkedHashMap<>(loanData);
        try { return work.get(); }
        catch (RuntimeException e) {
            studentData = oldStudents; equipmentData = oldEquipment; loanData = oldLoans;
            throw e;
        }
    }
}
