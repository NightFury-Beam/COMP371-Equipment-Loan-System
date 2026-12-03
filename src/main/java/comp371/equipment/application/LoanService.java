package comp371.equipment.application;
import comp371.equipment.domain.*;
import comp371.equipment.domain.policy.*;
import comp371.equipment.repository.*;
import java.time.*;
import java.util.*;
import java.util.function.Supplier;
public final class LoanService {
    private final RepositoryStore store;
    private final Clock clock;
    private final Supplier<String> loanIds;
    private final Map<EquipmentCategory, LoanPeriodPolicy> policies;
    public LoanService(RepositoryStore store, Clock clock) {
        this(store, clock, () -> "L-" + UUID.randomUUID(), Map.of(
            EquipmentCategory.CAMERA, new CameraLoanPolicy(), EquipmentCategory.LAPTOP, new LaptopLoanPolicy()));
    }
    public LoanService(RepositoryStore store, Clock clock, Supplier<String> ids,
                       Map<EquipmentCategory, LoanPeriodPolicy> policies) {
        this.store = Objects.requireNonNull(store); this.clock = Objects.requireNonNull(clock);
        this.loanIds = Objects.requireNonNull(ids); this.policies = Map.copyOf(policies);
        if (!this.policies.keySet().containsAll(EnumSet.allOf(EquipmentCategory.class)))
            throw new IllegalArgumentException("Every equipment category needs a loan period policy.");
    }
    public Loan request(String studentId, String equipmentId) {
        String id = loanIds.get();
        return store.transaction(() -> {
            Student student = student(studentId); EquipmentItem item = item(equipmentId);
            eligible(student, null);
            if (!item.available()) throw new RuleViolation("Equipment is unavailable.");
            boolean duplicate = history(student.id()).stream().anyMatch(l -> l.equipmentId().equals(item.id()) && l.isOpen());
            if (duplicate) throw new RuleViolation("This student already has an open request for this item.");
            if (store.loans().findById(id).isPresent()) throw new RuleViolation("Loan ID already exists.");
            Loan loan = Loan.request(id, student.id(), item.id(), today());
            store.loans().save(loan); return loan;
        });
    }
    public Loan approve(String id) {
        return store.transaction(() -> { Loan result = loan(id).approve(); store.loans().save(result); return result; });
    }
    public Loan reject(String id, String reason) {
        return store.transaction(() -> { Loan result = loan(id).reject(reason); store.loans().save(result); return result; });
    }
    public Loan checkOut(String id) {
        return store.transaction(() -> {
            Loan old = loan(id); EquipmentItem item = item(old.equipmentId());
            Loan result = old.checkOut(today(), policies.get(item.category()).days());
            eligible(student(old.studentId()), old.id());
            if (!item.available()) throw new RuleViolation("Equipment is unavailable; another loan may already hold it.");
            store.equipment().save(item.withAvailability(false)); store.loans().save(result); return result;
        });
    }
    public Loan returnLoan(String id) {
        return store.transaction(() -> {
            Loan old = loan(id); Loan result = old.returnOn(today());
            EquipmentItem item = item(old.equipmentId());
            store.equipment().save(item.withAvailability(true)); store.loans().save(result); return result;
        });
    }
    public int flagOverdue() {
        return store.transaction(() -> {
            int count = 0;
            for (Loan old : store.loans().findAll()) {
                Loan next = old.flagOverdue(today());
                if (next.status() != old.status()) { store.loans().save(next); count++; }
            }
            return count;
        });
    }
    public EquipmentItem registerEquipment(String id, String name, EquipmentCategory category) {
        EquipmentItem item = new EquipmentItem(id, name, category, true);
        return store.transaction(() -> {
            if (store.equipment().findById(item.id()).isPresent()) throw new RuleViolation("Equipment ID already exists.");
            store.equipment().save(item); return item;
        });
    }
    public void registerStudent(String id, String name, boolean active) {
        Student student = new Student(id, name, active);
        store.transaction(() -> {
            if (store.students().findById(student.id()).isPresent()) throw new RuleViolation("Student ID already exists.");
            store.students().save(student); return null;
        });
    }
    public List<EquipmentItem> availableEquipment(String search) {
        String query = search == null ? "" : search.trim().toLowerCase(Locale.ROOT);
        return store.equipment().findAll().stream().filter(EquipmentItem::available)
            .filter(i -> (i.id()+" "+i.name()+" "+i.category()).toLowerCase(Locale.ROOT).contains(query))
            .sorted(Comparator.comparing(EquipmentItem::id)).toList();
    }
    public List<Loan> history(String studentId) {
        return allLoans().stream().filter(l -> l.studentId().equals(studentId)).toList();
    }
    public List<Loan> allLoans() { return store.loans().findAll().stream().sorted(Comparator.comparing(Loan::requestedOn).thenComparing(Loan::id)).toList(); }
    public List<Student> students() { return store.students().findAll().stream().sorted(Comparator.comparing(Student::id)).toList(); }
    public LocalDate today() { return LocalDate.now(clock); }
    public Loan loan(String id) { return store.loans().findById(Checks.text(id, "Loan ID")).orElseThrow(() -> new RuleViolation("Loan not found.")); }
    private Student student(String id) { return store.students().findById(Checks.text(id, "Student ID")).orElseThrow(() -> new RuleViolation("Student not found.")); }
    private EquipmentItem item(String id) { return store.equipment().findById(Checks.text(id, "Equipment ID")).orElseThrow(() -> new RuleViolation("Equipment not found.")); }
    private void eligible(Student student, String excludedLoanId) {
        if (!student.active()) throw new RuleViolation("Student is inactive.");
        List<Loan> loans = history(student.id());
        if (loans.stream().anyMatch(l -> l.status() == LoanStatus.OVERDUE || l.isPastDue(today())))
            throw new RuleViolation("Return overdue equipment before requesting or checking out another item.");
        long active = loans.stream().filter(Loan::isOpen).filter(l -> !l.id().equals(excludedLoanId)).count();
        if (active >= 3) throw new RuleViolation("A student can have at most three open loans, including pending requests.");
    }
}
