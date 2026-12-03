package comp371.equipment.domain;
import java.time.LocalDate;
import java.util.Objects;
public record Loan(String id, String studentId, String equipmentId, LoanStatus status,
                   LocalDate requestedOn, LocalDate checkedOutOn, LocalDate dueOn,
                   LocalDate returnedOn, boolean lateReturn, String decisionNote) {
    public Loan {
        id = Checks.text(id, "Loan ID"); studentId = Checks.text(studentId, "Student ID");
        equipmentId = Checks.text(equipmentId, "Equipment ID");
        Objects.requireNonNull(status); Objects.requireNonNull(requestedOn);
        decisionNote = decisionNote == null ? "" : decisionNote;
    }
    public static Loan request(String id, String student, String equipment, LocalDate today) {
        return new Loan(id, student, equipment, LoanStatus.REQUESTED, today, null, null, null, false, "");
    }
    public Loan approve() { return LoanStates.forStatus(status).approve(this); }
    public Loan reject(String reason) { return LoanStates.forStatus(status).reject(this, Checks.text(reason, "Rejection reason")); }
    public Loan checkOut(LocalDate date, int days) { return LoanStates.forStatus(status).checkOut(this, date, days); }
    public Loan returnOn(LocalDate date) { return LoanStates.forStatus(status).returnOn(this, date); }
    public Loan flagOverdue(LocalDate date) { return LoanStates.forStatus(status).flagOverdue(this, date); }
    public boolean isOpen() { return status != LoanStatus.REJECTED && status != LoanStatus.RETURNED; }
    public boolean isHeld() { return status == LoanStatus.CHECKED_OUT || status == LoanStatus.OVERDUE; }
    public boolean isPastDue(LocalDate date) { return isHeld() && date.isAfter(dueOn); }
    Loan copy(LoanStatus next, LocalDate checkout, LocalDate due, LocalDate returned, boolean late, String note) {
        return new Loan(id, studentId, equipmentId, next, requestedOn, checkout, due, returned, late, note);
    }
}
