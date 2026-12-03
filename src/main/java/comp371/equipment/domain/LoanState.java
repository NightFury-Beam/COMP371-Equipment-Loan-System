package comp371.equipment.domain;
import java.time.LocalDate;
public interface LoanState {
    default Loan approve(Loan loan) { throw invalid(loan, "approve"); }
    default Loan reject(Loan loan, String reason) { throw invalid(loan, "reject"); }
    default Loan checkOut(Loan loan, LocalDate date, int days) { throw invalid(loan, "check out"); }
    default Loan returnOn(Loan loan, LocalDate date) { throw invalid(loan, "return"); }
    default Loan flagOverdue(Loan loan, LocalDate date) { return loan; }
    private RuleViolation invalid(Loan loan, String action) {
        return new RuleViolation("Cannot " + action + " a loan in " + loan.status() + " state.");
    }
}
